package com.example.rentease_api.service;

import com.example.rentease_api.dto.request.MoveOutRequest;
import com.example.rentease_api.dto.request.TenantCreateRequest;
import com.example.rentease_api.dto.response.TenantResponse;
import com.example.rentease_api.entity.Building;
import com.example.rentease_api.entity.Role;
import com.example.rentease_api.entity.Room;
import com.example.rentease_api.entity.Tenancy;
import com.example.rentease_api.entity.Tenant;
import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.RoleName;
import com.example.rentease_api.enums.RoomStatus;
import com.example.rentease_api.enums.TenancyStatus;
import com.example.rentease_api.enums.TenantType;
import com.example.rentease_api.exception.BadRequestException;
import com.example.rentease_api.exception.ConflictException;
import com.example.rentease_api.repository.PaymentRepository;
import com.example.rentease_api.repository.RoleRepository;
import com.example.rentease_api.repository.RoomRepository;
import com.example.rentease_api.repository.TenancyRepository;
import com.example.rentease_api.repository.TenantRepository;
import com.example.rentease_api.repository.UserRepository;
import com.example.rentease_api.security.AccessService;
import com.example.rentease_api.service.impl.TenantServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantServiceImplTest {

    @Mock RoomRepository roomRepository;
    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock TenantRepository tenantRepository;
    @Mock TenancyRepository tenancyRepository;
    @Mock PaymentRepository paymentRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AccessService accessService;

    @InjectMocks TenantServiceImpl service;

    @Test
    void create_whenRoomIsOccupied_throwsConflictAndCreatesNothing() {
        Room room = Room.builder()
                .roomNumber("101")
                .status(RoomStatus.OCCUPIED)
                .building(Building.builder().build())
                .build();
        when(roomRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(room));

        TenantCreateRequest request = new TenantCreateRequest("Rahul", "rahul@example.com", null, "Temp@1234",
                TenantType.FAMILY, 5L, 4, new BigDecimal("15000"), new BigDecimal("30000"), LocalDate.of(2026, 12, 1));

        assertThrows(ConflictException.class, () -> service.create(request));
        verifyNoInteractions(userRepository, tenantRepository);
    }

    @Test
    void create_whenEmailAlreadyRegistered_throwsConflict() {
        Room room = Room.builder()
                .roomNumber("101")
                .status(RoomStatus.AVAILABLE)
                .building(Building.builder().build())
                .build();
        when(roomRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(room));
        when(userRepository.existsByEmail("rahul@example.com")).thenReturn(true);

        TenantCreateRequest request = new TenantCreateRequest("Rahul", "rahul@example.com", null, "Temp@1234",
                TenantType.FAMILY, 5L, 4, new BigDecimal("15000"), new BigDecimal("30000"), LocalDate.of(2026, 12, 1));

        assertThrows(ConflictException.class, () -> service.create(request));
        verifyNoInteractions(tenantRepository, tenancyRepository);
    }

    @Test
    void create_happyPath_marksRoomOccupied() {
        Room room = Room.builder()
                .roomNumber("101")
                .status(RoomStatus.AVAILABLE)
                .building(Building.builder().build())
                .build();
        ReflectionTestUtils.setField(room, "id", 5L);
        Role tenantRole = Role.builder().name(RoleName.TENANT).build();
        User savedUser = User.builder().name("Rahul").email("rahul@example.com").role(tenantRole).build();
        Tenant savedTenant = Tenant.builder().user(savedUser).tenantType(TenantType.FAMILY).build();
        ReflectionTestUtils.setField(savedTenant, "id", 20L);
        Tenancy savedTenancy = Tenancy.builder().tenant(savedTenant).room(room).status(TenancyStatus.ACTIVE).build();
        ReflectionTestUtils.setField(savedTenancy, "id", 30L);

        when(roomRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(room));
        when(userRepository.existsByEmail("rahul@example.com")).thenReturn(false);
        when(roleRepository.findByName(RoleName.TENANT)).thenReturn(Optional.of(tenantRole));
        when(passwordEncoder.encode("Temp@1234")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(tenantRepository.save(any(Tenant.class))).thenReturn(savedTenant);
        when(tenancyRepository.save(any(Tenancy.class))).thenReturn(savedTenancy);

        TenantCreateRequest request = new TenantCreateRequest("Rahul", "rahul@example.com", null, "Temp@1234",
                TenantType.FAMILY, 5L, 4, new BigDecimal("15000"), new BigDecimal("30000"), LocalDate.of(2026, 12, 1));

        TenantResponse.Created response = service.create(request);

        assertEquals(RoomStatus.OCCUPIED, room.getStatus());
        assertEquals(20L, response.id());
        assertEquals(TenancyStatus.ACTIVE, response.status());
    }

    @Test
    void moveOut_withNoActiveTenancy_throwsConflict() {
        when(tenancyRepository.findByTenantIdAndStatus(1L, TenancyStatus.ACTIVE)).thenReturn(Optional.empty());

        assertThrows(ConflictException.class, () -> service.moveOut(1L, new MoveOutRequest(LocalDate.of(2027, 1, 1))));
    }

    @Test
    void moveOut_whenDateBeforeMoveIn_throwsBadRequest() {
        Tenancy tenancy = Tenancy.builder()
                .moveInDate(LocalDate.of(2026, 12, 1))
                .status(TenancyStatus.ACTIVE)
                .build();
        when(tenancyRepository.findByTenantIdAndStatus(1L, TenancyStatus.ACTIVE)).thenReturn(Optional.of(tenancy));

        assertThrows(BadRequestException.class, () -> service.moveOut(1L, new MoveOutRequest(LocalDate.of(2026, 11, 1))));
    }
}
