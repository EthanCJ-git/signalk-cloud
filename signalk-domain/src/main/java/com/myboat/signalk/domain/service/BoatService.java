package com.myboat.signalk.domain.service;

import com.myboat.signalk.domain.exception.BoatLimitExceededException;
import com.myboat.signalk.domain.exception.BoatNotFoundException;
import com.myboat.signalk.domain.exception.OrganizationNotFoundException;
import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatCredentials;
import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.tenant.Organization;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.port.outbound.*;

import java.util.List;

public class BoatService {

    private final Logger log;
    private final BoatRepository boatRepository;
    private final OrganizationRepository organizationRepository;
    private final FleetProvisioner fleetProvisioner;

    public BoatService(
            LoggerFactory loggerFactory,
            BoatRepository boatRepository,
            OrganizationRepository organizationRepository,
            FleetProvisioner fleetProvisioner) {
        this.log = loggerFactory.getLogger(BoatService.class);
        this.boatRepository = boatRepository;
        this.organizationRepository = organizationRepository;
        this.fleetProvisioner = fleetProvisioner;
    }

    public BoatRegistrationResult registerBoat(TenantId tenantId, String name, String serialNumber) {
        log.debug("Registering boat '{}' for tenant {}", name, tenantId);

        Organization org = organizationRepository.findById(tenantId)
                .orElseThrow(() -> new OrganizationNotFoundException(tenantId));

        int currentBoatCount = boatRepository.countByTenantId(tenantId);
        if (!org.canAddBoat(currentBoatCount)) {
            log.warn("Boat limit exceeded for tenant {} (current: {}, max: {})",
                    tenantId, currentBoatCount, org.tier().maxBoats());
            throw new BoatLimitExceededException(org.tier());
        }

        BoatId boatId = BoatId.generate();
        Boat boat = new Boat(boatId, tenantId, name, serialNumber);

        log.debug("Provisioning boat {} in IoT Core", boatId);
        FleetProvisioner.ProvisioningResult provisioningResult = fleetProvisioner.provisionBoat(boat).join();

        boat.markProvisioned(provisioningResult.thingName(), provisioningResult.certificateArn());
        boatRepository.save(boat);

        log.info("Successfully registered boat {} for tenant {}", boatId, tenantId);
        return new BoatRegistrationResult(boat, provisioningResult.credentials());
    }

    public Boat getBoat(BoatId boatId) {
        return boatRepository.findById(boatId)
                .orElseThrow(() -> new BoatNotFoundException(boatId));
    }

    public List<Boat> getBoatsForTenant(TenantId tenantId) {
        return boatRepository.findByTenantId(tenantId);
    }

    public void removeBoat(BoatId boatId) {
        log.debug("Removing boat {}", boatId);

        Boat boat = getBoat(boatId);

        if (boat.isProvisioned()) {
            log.debug("Deprovisioning boat {} from IoT Core", boatId);
            fleetProvisioner.deprovisionBoat(boat).join();
        }

        boatRepository.delete(boatId);
        log.info("Successfully removed boat {}", boatId);
    }

    public void recordBoatConnection(String iotThingName) {
        boatRepository.findByIotThingName(iotThingName)
                .ifPresent(boat -> {
                    boat.recordConnection();
                    boatRepository.save(boat);
                    log.trace("Recorded connection for boat {}", boat.id());
                });
    }

    public record BoatRegistrationResult(Boat boat, BoatCredentials credentials) {}
}
