import type {
  CreateOrderRequest,
  EventView,
  OrderAccepted,
  OrderDetails,
  OrderStatus,
  OrderSummary,
  Page,
  Plan,
} from '../types/order';
import { getJson, postJson } from './http';

export interface OrderListParams {
  status: OrderStatus | null;
  page: number;
  size: number;
}

export const ordersApi = {
  plans: () => getJson<Plan[]>('/api/v1/plans'),
  place: (request: CreateOrderRequest) => postJson<OrderAccepted>('/api/v1/orders', request),
  details: (orderId: string) => getJson<OrderDetails>(`/api/v1/orders/${orderId}`),
  list: ({ status, page, size }: OrderListParams) => {
    const query = new URLSearchParams({ page: String(page), size: String(size) });
    if (status) {
      query.set('status', status);
    }
    return getJson<Page<OrderSummary>>(`/api/v1/orders?${query.toString()}`);
  },
  recentEvents: () => getJson<EventView[]>('/api/v1/events'),
  orderStreamUrl: (orderId: string) => `/api/v1/orders/${orderId}/stream`,
  eventStreamUrl: '/api/v1/events/stream',
};
