export interface ChatDetail {
  label: string;
  value: string;
}

export interface ChatAction {
  title: string;
  destructive: boolean;
  details: ChatDetail[];
}

/** Changes the assistant wants to make: nothing is changed before the user confirms. */
export interface ChatConfirmation {
  id: string;
  actions: ChatAction[];
}

export interface ChatResponse {
  conversationId: string;
  reply: string;
  confirmation: ChatConfirmation | null;
}
