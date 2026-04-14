package com.itda.webrtc.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class RoomManager {
    
    // Room ID -> Set of WebSocketSessions
    private final Map<String, Set<WebSocketSession>> rooms = new ConcurrentHashMap<>();
    
    // Session ID -> Room ID
    private final Map<String, String> sessionRoomMap = new ConcurrentHashMap<>();

    // Room ID -> Host Session ID
    private final Map<String, String> roomHosts = new ConcurrentHashMap<>();

    public void addSessionToRoom(String roomId, WebSocketSession session, boolean isHost) {
        rooms.putIfAbsent(roomId, new CopyOnWriteArraySet<>());
        rooms.get(roomId).add(session);
        sessionRoomMap.put(session.getId(), roomId);
        
        if (isHost) {
            roomHosts.put(roomId, session.getId());
        }
    }

    public void removeSession(WebSocketSession session) {
        String roomId = sessionRoomMap.remove(session.getId());
        if (roomId != null && rooms.containsKey(roomId)) {
            rooms.get(roomId).remove(session);
            if (rooms.get(roomId).isEmpty()) {
                rooms.remove(roomId);
                roomHosts.remove(roomId);
            }
        }
    }

    public Set<WebSocketSession> getSessionsForRoom(String roomId) {
         return rooms.getOrDefault(roomId, new CopyOnWriteArraySet<>());
    }

    public String getRoomForSession(String sessionId) {
        return sessionRoomMap.get(sessionId);
    }

    public boolean isHost(String roomId, String sessionId) {
        String hostSessionId = roomHosts.get(roomId);
        return hostSessionId != null && hostSessionId.equals(sessionId);
    }
}
