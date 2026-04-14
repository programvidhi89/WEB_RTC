package com.itda.webrtc.websocket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SignalingMessage {
    private String type; // e.g., 'join-room', 'offer', 'answer', 'ice-candidate', 'leave-room', 'kicked', 'muted'
    private String roomId;
    private String senderId; // Session ID or User ID
    private String targetId; // Can be specific peer's session ID
    private Object data; // Stores SDP or ICE candidate payload, or host commands
    private boolean isHost;
}
