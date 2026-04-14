package com.itda.webrtc.controller;

import com.itda.webrtc.model.Room;
import com.itda.webrtc.model.User;
import com.itda.webrtc.repository.RoomRepository;
import com.itda.webrtc.repository.UserRepository;
import com.itda.webrtc.security.UserDetailsImpl;
import com.itda.webrtc.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    @Autowired
    RoomRepository roomRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    EmailService emailService;

    // Creates a room (requires authentication)
    @PostMapping
    public ResponseEntity<?> createRoom(@RequestBody Map<String, String> request) {
        UserDetailsImpl userDetails = (UserDetailsImpl) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        User host = userRepository.findById(userDetails.getId()).orElse(null);

        if (host == null) {
            return ResponseEntity.badRequest().body("Host not found");
        }

        String roomName = request.getOrDefault("name", "Meeting by " + host.getUsername());
        String roomId = UUID.randomUUID().toString();

        Room room = Room.builder()
                .id(roomId)
                .name(roomName)
                .host(host)
                .createdAt(LocalDateTime.now())
                .active(true)
                .build();

        roomRepository.save(room);

        return ResponseEntity.ok(Map.of(
                "roomId", room.getId(),
                "name", room.getName(),
                "hostId", host.getId().toString()
        ));
    }

    // Sends an email invite
    @PostMapping("/{roomId}/invite")
    public ResponseEntity<?> inviteUser(@PathVariable String roomId, @RequestBody Map<String, String> request) {
        String email = request.get("email");
        String joinUrl = request.get("joinUrl"); // e.g. https://frontend.com/join/ROOM_ID

        Optional<Room> roomOpt = roomRepository.findById(roomId);
        if (roomOpt.isEmpty()) {
            return ResponseEntity.badRequest().body("Room not found");
        }

        Room room = roomOpt.get();

        // Optional: verify that the requester is the host
        UserDetailsImpl userDetails = (UserDetailsImpl) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (!room.getHost().getId().equals(userDetails.getId())) {
             return ResponseEntity.status(403).body("Only host can invite participants");
        }

        emailService.sendInviteEmail(email, room.getName(), joinUrl);

        return ResponseEntity.ok("Invite sent successfully.");
    }

    // Public endpoint to check if room is valid before joining
    @GetMapping("/public/{roomId}")
    public ResponseEntity<?> getRoomInfo(@PathVariable String roomId) {
        Optional<Room> roomOpt = roomRepository.findById(roomId);
        if (roomOpt.isEmpty() || !roomOpt.get().isActive()) {
            return ResponseEntity.notFound().build();
        }

        Room room = roomOpt.get();
        return ResponseEntity.ok(Map.of(
                "id", room.getId(),
                "name", room.getName(),
                "hostId", room.getHost().getId()
        ));
    }
}
