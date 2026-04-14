package com.itda.webrtc.repository;

import com.itda.webrtc.model.Room;
import com.itda.webrtc.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoomRepository extends JpaRepository<Room, String> {
    List<Room> findByHost(User host);
}
