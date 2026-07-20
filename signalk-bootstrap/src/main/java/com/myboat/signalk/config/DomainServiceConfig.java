package com.myboat.signalk.config;

import com.myboat.signalk.domain.port.outbound.*;
import com.myboat.signalk.domain.service.*;
import com.myboat.signalk.infrastructure.logging.Slf4jLoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DomainServiceConfig {

    @Bean
    public LoggerFactory loggerFactory() {
        return new Slf4jLoggerFactory();
    }

    @Bean
    public TrueWindCalculator trueWindCalculator() {
        return new TrueWindCalculator();
    }

    @Bean
    public OrganizationService organizationService(
            LoggerFactory loggerFactory,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            BillingProvider billingProvider) {
        return new OrganizationService(
                loggerFactory,
                organizationRepository,
                memberRepository,
                billingProvider
        );
    }

    @Bean
    public BoatService boatService(
            LoggerFactory loggerFactory,
            BoatRepository boatRepository,
            OrganizationRepository organizationRepository,
            FleetProvisioner fleetProvisioner) {
        return new BoatService(
                loggerFactory,
                boatRepository,
                organizationRepository,
                fleetProvisioner
        );
    }

    @Bean
    public SubscriptionService subscriptionService(
            LoggerFactory loggerFactory,
            OrganizationRepository organizationRepository,
            BillingProvider billingProvider) {
        return new SubscriptionService(
                loggerFactory,
                organizationRepository,
                billingProvider
        );
    }

    @Bean
    public SensorDataService sensorDataService(
            LoggerFactory loggerFactory,
            SensorDataRepository sensorDataRepository,
            RealtimePublisher realtimePublisher,
            StateStore stateStore,
            TrueWindCalculator trueWindCalculator,
            TripService tripService) {
        return new SensorDataService(
                loggerFactory,
                sensorDataRepository,
                realtimePublisher,
                stateStore,
                trueWindCalculator,
                tripService
        );
    }

    @Bean
    public TripService tripService(
            LoggerFactory loggerFactory,
            TripRepository tripRepository,
            BoatRepository boatRepository,
            StateStore stateStore) {
        return new TripService(
                loggerFactory,
                tripRepository,
                boatRepository,
                stateStore
        );
    }

    @Bean
    public AuthorizationService authorizationService(
            LoggerFactory loggerFactory,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            BoatRepository boatRepository) {
        return new AuthorizationService(
                loggerFactory,
                organizationRepository,
                memberRepository,
                boatRepository
        );
    }
}
