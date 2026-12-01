export type OrderStatus = 'PENDING' | 'PAID' | 'ACTIVE' | 'REJECTED' | 'FAILED' | 'REFUNDED';

export const ORDER_STATUSES: OrderStatus[] = [
  'PENDING',
  'PAID',
  'ACTIVE',
  'REJECTED',
  'FAILED',
  'REFUNDED',
];

export const FINAL_STATUSES: OrderStatus[] = ['ACTIVE', 'REJECTED', 'REFUNDED'];

export interface Plan {
  code: string;
  name: string;
  monthlyPrice: number;
  dataGb: number;
  description: string;
}

export interface CreateOrderRequest {
  customerId: string;
  planCode: string;
  phoneNumber: string;
}

export interface OrderAccepted {
  orderId: string;
  status: OrderStatus;
}

export interface StatusChange {
  status: OrderStatus;
  changedAt: string;
}

export interface EventView {
  eventId: string;
  orderId: string;
  eventType: string;
  sourceService: string;
  occurredAt: string;
  details: Record<string, string>;
}

export interface OrderDetails {
  id: string;
  customerId: string;
  planCode: string;
  phoneNumber: string;
  monthlyPrice: number;
  status: OrderStatus;
  createdAt: string;
  updatedAt: string;
  statusHistory: StatusChange[];
  timeline: EventView[];
}

export interface OrderSummary {
  id: string;
  customerId: string;
  planCode: string;
  phoneNumber: string;
  status: OrderStatus;
  createdAt: string;
  updatedAt: string;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
