export type Channel = 'SMS' | 'EMAIL';

export interface Notification {
  id: string;
  orderId: string;
  channel: Channel;
  recipient: string;
  message: string;
  sentAt: string;
}
