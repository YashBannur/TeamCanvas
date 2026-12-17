import { useEffect } from "react";
import { Client } from "@stomp/stompjs";
import { useAuth } from "../context/AuthContext";
import { getAccessToken } from "../services/tokenStore";
import { directMessageService } from "../services/directMessageService";

const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";
const WS_URL = `${API_URL.replace(/\/+$/, "").replace(/^http/, "ws")}/ws`;

/** Keeps the signed-in user's presence online across the whole authenticated app. */
export default function PresenceConnection() {
  const { user } = useAuth();

  useEffect(() => {
    if (!user) return undefined;
    const client = new Client({
      brokerURL: WS_URL,
      reconnectDelay: 4000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      beforeConnect: async () => {
        const token = getAccessToken();
        client.connectHeaders = token ? { Authorization: `Bearer ${token}` } : {};
      },
      onConnect: () => {
        client.subscribe("/user/queue/presence", () => {});
        client.subscribe("/user/queue/direct-messages", (frame) => {
          const message = JSON.parse(frame.body);
          if (message.senderId !== user.id && !message.deliveredAt) {
            directMessageService.markDelivered(message.conversationId, message.id).catch(() => {});
          }
        });
      },
    });
    client.activate();
    return () => { client.deactivate(); };
  }, [user]);

  return null;
}
