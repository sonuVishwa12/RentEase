package com.example.rentease_api.dto.response;

import com.example.rentease_api.entity.Room;
import com.example.rentease_api.entity.Tenancy;
import com.example.rentease_api.entity.Tenant;
import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.RoomStatus;
import com.example.rentease_api.enums.RoomType;
import com.example.rentease_api.enums.TenancyStatus;
import com.example.rentease_api.enums.TenantType;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class TenantResponse {
    private TenantResponse() {}

    public record Created(Long id, Long tenancyId, Long roomId, TenancyStatus status) {}

    public record ListItem(Long id, String name, String email, TenantType tenantType,
                           Long buildingId, String buildingName, Long roomId, String roomNumber,
                           Integer peopleCount, TenancyStatus status) {
        public static ListItem from(Tenancy t) {
            Tenant tenant = t.getTenant();
            Room room = t.getRoom();
            return new ListItem(tenant.getId(), tenant.getUser().getName(), tenant.getUser().getEmail(),
                    tenant.getTenantType(), room.getBuilding().getId(), room.getBuilding().getName(),
                    room.getId(), room.getRoomNumber(), t.getPeopleCount(), t.getStatus());
        }
    }

    public record TenancyInfo(Long id, Long roomId, String roomNumber, RoomType roomType,
                              Long buildingId, String buildingName, Integer peopleCount,
                              BigDecimal monthlyRent, BigDecimal depositAmount,
                              LocalDate moveInDate, LocalDate moveOutDate, TenancyStatus status) {
        public static TenancyInfo from(Tenancy t) {
            Room r = t.getRoom();
            return new TenancyInfo(t.getId(), r.getId(), r.getRoomNumber(), r.getRoomType(),
                    r.getBuilding().getId(), r.getBuilding().getName(), t.getPeopleCount(),
                    t.getMonthlyRent(), t.getDepositAmount(), t.getMoveInDate(), t.getMoveOutDate(), t.getStatus());
        }
    }

    public record Detail(Long id, Long userId, String name, String email, String phone,
                         TenantType tenantType, TenancyInfo tenancy) {
        public static Detail from(Tenant tenant, Tenancy tenancy) {
            User u = tenant.getUser();
            return new Detail(tenant.getId(), u.getId(), u.getName(), u.getEmail(), u.getPhone(),
                    tenant.getTenantType(), TenancyInfo.from(tenancy));
        }
    }

    public record MoveOut(Long id, Long tenancyId, Long roomId, TenancyStatus tenancyStatus,
                          LocalDate moveOutDate, RoomStatus roomStatus) {}
}
