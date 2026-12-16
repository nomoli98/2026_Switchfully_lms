export interface ChatConfirmationRequest {
  conversationId: string;
  confirmationId: string;
  approved: boolean;
}
