import type { Notification } from '../types/notification';
import { getJson } from './http';

export const notificationsApi = {
  forOrder: (orderId: string) =>
    getJson<Notification[]>(`/api/v1/notifications?orderId=${encodeURIComponent(orderId)}`),
};
