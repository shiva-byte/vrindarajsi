import messages from "@/messages/en.json";

type MessageKey = keyof typeof messages;
type MessageValues = Record<string, string | number>;

export function t(key: MessageKey, values: MessageValues = {}) {
  return Object.entries(values).reduce(
    (message, [name, value]) => message.replaceAll(`{${name}}`, String(value)),
    messages[key],
  );
}
