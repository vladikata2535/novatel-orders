import type { OrderListParams } from './ordersApi';

export const queryKeys = {
  plans: ['plans'] as const,
  orders: (params: OrderListParams) => ['orders', params] as const,
  order: (orderId: string) => ['order', orderId] as const,
  notifications: (orderId: string) => ['notifications', orderId] as const,
  recentEvents: ['events', 'recent'] as const,
};
