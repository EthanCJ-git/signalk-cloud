package com.myboat.signalk.domain.port.outbound;

import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.tenant.TenantId;

import java.util.List;
import java.util.Optional;

public interface BoatRepository {
    void save(Boat boat);
    Optional<Boat> findById(BoatId id);
    Optional<Boat> findByIotThingName(String thingName);
    List<Boat> findByTenantId(TenantId tenantId);
    int countByTenantId(TenantId tenantId);
    void delete(BoatId id);
}
