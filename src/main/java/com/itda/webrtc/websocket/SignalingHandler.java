package com.itda.webrtc.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Set;

@Component
public class SignalingHandler extends TextWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(SignalingHandler.class);
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private RoomManager roomManager;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        logger.info("New WebSocket connection established: {}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        SignalingMessage sigMsg = objectMapper.readValue(message.getPayload(), SignalingMessage.class);
        String roomId = sigMsg.getRoomId();
        
        if (roomId == null) return;

        switch (sigMsg.getType()) {
            case "join-room":
                // Attach session to room
                roomManager.addSessionToRoom(roomId, session, sigMsg.isHost());
                logger.info("User {} joined room {}", session.getId(), roomId);
                
                // Notify other participants in the room
                broadcastToOthers(roomId, session, message);
                break;
                
            case "offer":
            case "answer":
            case "ice-candidate":
                // WebRTC negotiation messages - route to target or broadcast
                if (sigMsg.getTargetId() != null) {
                    sendToSpecificSession(roomId, sigMsg.getTargetId(), message);
                } else {
                    broadcastToOthers(roomId, session, message);
                }
                break;
                
            case "mute-participant":
            case "kick-participant":
                // Only host can mute or kick
                if (roomManager.isHost(roomId, session.getId())) {
                    if (sigMsg.getTargetId() != null) {
                        sendToSpecificSession(roomId, sigMsg.getTargetId(), message);
                    }
                } else {
                    logger.warn("Non-host {} attempted to {} in room {}", session.getId(), sigMsg.getType(), roomId);
                }
                break;
                
            case "leave-room":
                roomManager.removeSession(session);
                logger.info("User {} left room {}", session.getId(), roomId);
                broadcastToOthers(roomId, session, message);
                break;
                
            default:
                logger.warn("Unknown message type: {}", sigMsg.getType());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String roomId = roomManager.getRoomForSession(session.getId());
        if (roomId != null) {
            // Create leave message
            SignalingMessage leaveMsg = new SignalingMessage();
            leaveMsg.setType("leave-room");
            leaveMsg.setRoomId(roomId);
            leaveMsg.setSenderId(session.getId());
            
            roomManager.removeSession(session);
            
            // Notify others
            TextMessage textMessage = new TextMessage(objectMapper.writeValueAsString(leaveMsg));
            broadcastToOthers(roomId, session, textMessage);
        }
        logger.info("WebSocket connection closed: {}", session.getId());
    }

    private void broadcastToOthers(String roomId, WebSocketSession senderSession, TextMessage message) throws IOException {
        Set<WebSocketSession> sessions = roomManager.getSessionsForRoom(roomId);
        for (WebSocketSession s : sessions) {
            if (s.isOpen() && !s.getId().equals(senderSession.getId())) {
                s.sendMessage(message);
            }
        }
    }

    private void sendToSpecificSession(String roomId, String targetSessionId, TextMessage message) throws IOException {
        Set<WebSocketSession> sessions = roomManager.getSessionsForRoom(roomId);
        for (WebSocketSession s : sessions) {
            if (s.isOpen() && s.getId().equals(targetSessionId)) {
                s.sendMessage(message);
                break;
            }
        }
    }
}
