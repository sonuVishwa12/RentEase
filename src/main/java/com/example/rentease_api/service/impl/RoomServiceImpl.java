package com.example.rentease_api.service.impl;

import com.example.rentease_api.dto.request.RoomRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.RoomResponse;
import com.example.rentease_api.entity.Building;
import com.example.rentease_api.entity.Room;
import com.example.rentease_api.enums.RoomStatus;
import com.example.rentease_api.exception.ConflictException;
import com.example.rentease_api.exception.ResourceNotFoundException;
import com.example.rentease_api.repository.RoomRepository;
import com.example.rentease_api.repository.TenancyRepository;
import com.example.rentease_api.security.AccessService;
import com.example.rentease_api.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final TenancyRepository tenancyRepository;
    private final AccessService accessService;

    @Override
    @Transactional
    public RoomResponse create(Long buildingId, RoomRequest request) {
        Building building = accessService.requireBuildingAccess(buildingId);
        String number = request.roomNumber().trim();
        if (roomRepository.existsByBuildingIdAndRoomNumber(buildingId, number)) {
            throw new ConflictException("Room " + number + " already exists in this building");
        }
        Room room = Room.builder()
                .building(building)
                .roomNumber(number)
                .roomType(request.roomType())
                .status(RoomStatus.AVAILABLE)
                .build();
        return RoomResponse.from(roomRepository.save(room));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RoomResponse> list(Long buildingId, RoomStatus status, Pageable pageable) {
        accessService.requireBuildingAccess(buildingId);
        Page<Room> page = status == null
                ? roomRepository.findByBuildingId(buildingId, pageable)
                : roomRepository.findByBuildingIdAndStatus(buildingId, status, pageable);
        return PageResponse.of(page.map(RoomResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public RoomResponse get(Long id) {
        Room room = findRoom(id);
        accessService.requireBuildingAccess(room.getBuilding().getId());
        return RoomResponse.from(room);
    }

    @Override
    @Transactional
    public RoomResponse update(Long id, RoomRequest request) {
        Room room = findRoom(id);
        accessService.requireBuildingAccess(room.getBuilding().getId());
        String number = request.roomNumber().trim();
        if (!number.equals(room.getRoomNumber())
                && roomRepository.existsByBuildingIdAndRoomNumber(room.getBuilding().getId(), number)) {
            throw new ConflictException("Room " + number + " already exists in this building");
        }
        room.setRoomNumber(number);
        room.setRoomType(request.roomType());
        return RoomResponse.from(roomRepository.save(room));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Room room = findRoom(id);
        accessService.requireBuildingAccess(room.getBuilding().getId());
        if (tenancyRepository.existsByRoomId(id)) {
            throw new ConflictException("Room has tenancy history and cannot be deleted");
        }
        roomRepository.delete(room);
    }

    private Room findRoom(Long id) {
        return roomRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Room not found"));
    }
}
