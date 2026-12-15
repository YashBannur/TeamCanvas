import { useCallback, useEffect, useRef, useState } from "react";
import { Client } from "@stomp/stompjs";
import { MessageCircle, Send } from "lucide-react";
import { useAuth } from "../../context/AuthContext";
import { getAccessToken } from "../../services/tokenStore";
import { directMessageService } from "../../services/directMessageService";
import "./DirectMessages.css";

const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";
const WS_URL = `${API_URL.replace(/\/+$/, "").replace(/^http/, "ws")}/ws`;

function addUniqueMessage(current, incoming) {
  if (current.some((message) => message.id === incoming.id)) {
    return current;
  }
  return [...current, incoming];
}

export default function DirectMessages() {
  const { user } = useAuth();
  const [contacts, setContacts] = useState([]);
  const [conversations, setConversations] = useState([]);
  const [activeConversation, setActiveConversation] = useState(null);
  const [messages, setMessages] = useState([]);
  const [draft, setDraft] = useState("");
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState("");
  const activeConversationRef = useRef(null);
  const messageListRef = useRef(null);

  useEffect(() => {
    activeConversationRef.current = activeConversation;
  }, [activeConversation]);

  const refreshLists = useCallback(async () => {
    const [nextContacts, nextConversations] = await Promise.all([
      directMessageService.getContacts(),
      directMessageService.getConversations(),
    ]);
    setContacts(nextContacts);
    setConversations(nextConversations);
  }, []);

  useEffect(() => {
    let cancelled = false;

    Promise.all([
      directMessageService.getContacts(),
      directMessageService.getConversations(),
    ])
      .then(([nextContacts, nextConversations]) => {
        if (!cancelled) {
          setContacts(nextContacts);
          setConversations(nextConversations);
        }
      })
      .catch(() => {
        if (!cancelled) setError("Could not load your messages.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    if (!user) return undefined;

    const client = new Client({
      brokerURL: WS_URL,
      reconnectDelay: 4000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      beforeConnect: async () => {
        const token = getAccessToken();
        client.connectHeaders = token
          ? { Authorization: `Bearer ${token}` }
          : {};
      },
      onConnect: () => {
        client.subscribe("/user/queue/direct-messages", (frame) => {
          const incoming = JSON.parse(frame.body);
          const active = activeConversationRef.current;

          if (active?.conversationId === incoming.conversationId) {
            setMessages((current) => addUniqueMessage(current, incoming));
          }

          refreshLists().catch(() => {});
        });
      },
      onStompError: () => {
        setError("Live updates disconnected. Reconnecting…");
      },
      onWebSocketClose: () => {
        setError("Live updates disconnected. Reconnecting…");
      },
    });

    client.activate();
    return () => {
      client.deactivate();
    };
  }, [user, refreshLists]);

  useEffect(() => {
    if (!activeConversation) {
      setMessages([]);
      return undefined;
    }

    let cancelled = false;
    directMessageService
      .getMessages(activeConversation.conversationId)
      .then((items) => {
        if (!cancelled) setMessages(items);
      })
      .catch(() => {
        if (!cancelled) setError("Could not load this conversation.");
      });

    return () => {
      cancelled = true;
    };
  }, [activeConversation]);

  useEffect(() => {
    messageListRef.current?.scrollTo({
      top: messageListRef.current.scrollHeight,
      behavior: "smooth",
    });
  }, [messages]);

  const openConversation = async (contact) => {
    setError("");
    try {
      const conversation =
        conversations.find((item) => item.otherUserId === contact.userId)
        ?? await directMessageService.startConversation(contact.userId);

      setActiveConversation(conversation);
      await refreshLists();
    } catch {
      setError("Could not open a conversation with this person.");
    }
  };

  const send = async (event) => {
    event.preventDefault();
    const content = draft.trim();
    if (!content || !activeConversation || sending) return;

    setSending(true);
    setError("");
    try {
      const saved = await directMessageService.sendMessage(
        activeConversation.conversationId,
        content,
      );
      setMessages((current) => addUniqueMessage(current, saved));
      setDraft("");
      await refreshLists();
    } catch {
      setError("Message could not be sent. Please try again.");
    } finally {
      setSending(false);
    }
  };

  const activeUserId = activeConversation?.otherUserId;
  const contactById = new Map(contacts.map((contact) => [contact.userId, contact]));
  const listedContactIds = new Set(conversations.map((item) => item.otherUserId));
  const newContacts = contacts.filter((contact) => !listedContactIds.has(contact.userId));

  return (
    <section className="direct-messages">
      <header className="direct-messages__heading">
        <div>
          <h1>Direct messages</h1>
          <p>Private conversations with people in your workspaces.</p>
        </div>
        <MessageCircle aria-hidden="true" />
      </header>

      {error && <p className="direct-messages__error" role="status">{error}</p>}

      <div className="direct-messages__panel">
        <aside className="direct-messages__people">
          <h2>Conversations</h2>
          {loading ? (
            <p className="direct-messages__muted">Loading…</p>
          ) : (
            <>
              {conversations.map((conversation) => (
                <button
                  type="button"
                  key={conversation.conversationId}
                  className={`direct-messages__person ${
                    activeConversation?.conversationId === conversation.conversationId
                      ? "is-active"
                      : ""
                  }`}
                  onClick={() => setActiveConversation(conversation)}
                >
                  <span className="direct-messages__avatar">
                    {(conversation.otherUserName || "?").charAt(0).toUpperCase()}
                  </span>
                  <span className="direct-messages__person-copy">
                    <strong>{conversation.otherUserName}</strong>
                    <small>{conversation.otherUserEmail}</small>
                  </span>
                </button>
              ))}

              {newContacts.length > 0 && (
                <>
                  <h3>Start a conversation</h3>
                  {newContacts.map((contact) => (
                    <button
                      type="button"
                      key={contact.userId}
                      className="direct-messages__person"
                      onClick={() => openConversation(contact)}
                    >
                      <span className="direct-messages__avatar">
                        {(contact.name || "?").charAt(0).toUpperCase()}
                      </span>
                      <span className="direct-messages__person-copy">
                        <strong>{contact.name}</strong>
                        <small>{contact.email}</small>
                      </span>
                    </button>
                  ))}
                </>
              )}

              {contacts.length === 0 && (
                <p className="direct-messages__muted">
                  No other members share a workspace with you yet.
                </p>
              )}
            </>
          )}
        </aside>

        <div className="direct-messages__chat">
          {activeConversation ? (
            <>
              <header className="direct-messages__chat-heading">
                <span className="direct-messages__avatar">
                  {(activeConversation.otherUserName || "?").charAt(0).toUpperCase()}
                </span>
                <div>
                  <strong>{activeConversation.otherUserName}</strong>
                  <small>{activeConversation.otherUserEmail}</small>
                </div>
              </header>

              <div className="direct-messages__history" ref={messageListRef}>
                {messages.length === 0 ? (
                  <p className="direct-messages__muted direct-messages__empty">
                    Say hello to start this conversation.
                  </p>
                ) : (
                  messages.map((message) => (
                    <article
                      key={message.id}
                      className={`direct-messages__bubble ${
                        message.senderId === user?.id ? "is-mine" : ""
                      }`}
                    >
                      {message.senderId !== user?.id && (
                        <strong>{message.senderName}</strong>
                      )}
                      <p>{message.content}</p>
                      <time dateTime={message.createdAt}>
                        {new Date(message.createdAt).toLocaleTimeString([], {
                          hour: "numeric",
                          minute: "2-digit",
                        })}
                      </time>
                    </article>
                  ))
                )}
              </div>

              <form className="direct-messages__composer" onSubmit={send}>
                <textarea
                value={draft}
                onChange={(event) => setDraft(event.target.value)}
                onKeyDown={(event) => {
                    if (
                    event.key === "Enter" &&
                    !event.shiftKey &&
                    !event.nativeEvent.isComposing
                    ) {
                    event.preventDefault();
                    event.currentTarget.form?.requestSubmit();
                    }
                }}
                placeholder="Write a message…"
                maxLength={4000}
                rows={1}
                aria-label="Message"
                />
                <button
                  type="submit"
                  disabled={!draft.trim() || sending}
                  aria-label="Send message"
                >
                  <Send size={18} />
                </button>
              </form>
            </>
          ) : (
            <div className="direct-messages__empty-state">
              <MessageCircle size={34} />
              <h2>Your direct messages</h2>
              <p>Select a conversation or choose someone to message.</p>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}