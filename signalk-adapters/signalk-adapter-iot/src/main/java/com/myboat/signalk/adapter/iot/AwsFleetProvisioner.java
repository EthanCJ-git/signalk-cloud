package com.myboat.signalk.adapter.iot;

import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatCredentials;
import com.myboat.signalk.domain.port.outbound.FleetProvisioner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.iot.IotClient;
import software.amazon.awssdk.services.iot.model.*;

import java.util.concurrent.CompletableFuture;

@Component
public class AwsFleetProvisioner implements FleetProvisioner {

    private final IotClient iotClient;
    private final IotConfig config;

    public AwsFleetProvisioner(IotClient iotClient, IotConfig config) {
        this.iotClient = iotClient;
        this.config = config;
    }

    @Override
    public CompletableFuture<ProvisioningResult> provisionBoat(Boat boat) {
        return CompletableFuture.supplyAsync(() -> {
            String thingName = generateThingName(boat);

            // Create Thing
            CreateThingResponse thingResponse = iotClient.createThing(CreateThingRequest.builder()
                    .thingName(thingName)
                    .thingTypeName(config.getThingTypeName())
                    .attributePayload(AttributePayload.builder()
                            .attributes(java.util.Map.of(
                                    "tenantId", boat.tenantId().value(),
                                    "boatId", boat.id().value(),
                                    "boatName", boat.name()
                            ))
                            .build())
                    .build());

            // Create certificate
            CreateKeysAndCertificateResponse certResponse = iotClient.createKeysAndCertificate(
                    CreateKeysAndCertificateRequest.builder()
                            .setAsActive(true)
                            .build());

            String certificateArn = certResponse.certificateArn();

            // Attach policy to certificate
            iotClient.attachPolicy(AttachPolicyRequest.builder()
                    .policyName(config.getBoatPolicyName())
                    .target(certificateArn)
                    .build());

            // Attach certificate to thing
            iotClient.attachThingPrincipal(AttachThingPrincipalRequest.builder()
                    .thingName(thingName)
                    .principal(certificateArn)
                    .build());

            BoatCredentials credentials = new BoatCredentials(
                    certResponse.certificatePem(),
                    certResponse.keyPair().privateKey(),
                    config.getRootCaPem(),
                    config.getIotEndpoint(),
                    thingName
            );

            return new ProvisioningResult(thingName, certificateArn, credentials);
        });
    }

    @Override
    public CompletableFuture<Void> deprovisionBoat(Boat boat) {
        return CompletableFuture.runAsync(() -> {
            if (boat.iotThingName() == null) {
                return;
            }

            String thingName = boat.iotThingName();
            String certificateArn = boat.iotCertificateArn();

            if (certificateArn != null) {
                // Detach and deactivate certificate
                String certificateId = extractCertificateId(certificateArn);

                iotClient.detachThingPrincipal(DetachThingPrincipalRequest.builder()
                        .thingName(thingName)
                        .principal(certificateArn)
                        .build());

                iotClient.detachPolicy(DetachPolicyRequest.builder()
                        .policyName(config.getBoatPolicyName())
                        .target(certificateArn)
                        .build());

                iotClient.updateCertificate(UpdateCertificateRequest.builder()
                        .certificateId(certificateId)
                        .newStatus(CertificateStatus.INACTIVE)
                        .build());

                iotClient.deleteCertificate(DeleteCertificateRequest.builder()
                        .certificateId(certificateId)
                        .forceDelete(true)
                        .build());
            }

            // Delete thing
            iotClient.deleteThing(DeleteThingRequest.builder()
                    .thingName(thingName)
                    .build());
        });
    }

    private String generateThingName(Boat boat) {
        return "boat-" + boat.id().value();
    }

    private String extractCertificateId(String certificateArn) {
        // arn:aws:iot:region:account:cert/certificateId
        String[] parts = certificateArn.split("/");
        return parts[parts.length - 1];
    }
}
