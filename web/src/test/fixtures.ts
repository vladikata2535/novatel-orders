import type { EventView, OrderDetails, OrderStatus, Plan } from '../types/order';

export const plans: Plan[] = [
  { code: 'NOVA-S', name: 'Nova S', monthlyPrice: 15.99, dataGb: 10, description: '10 GB' },
  { code: 'NOVA-M', name: 'Nova M', monthlyPrice: 29.99, dataGb: 40, description: '40 GB' },
];

const ORDER_ID = '3f2b9c1a-0000-4000-8000-000000000001';

function event(
  eventType: string,
  sourceService: string,
  details: Record<string, string>,
): EventView {
  return {
    eventId: `${eventType}-id`,
    orderId: ORDER_ID,
    eventType,
    sourceService,
    occurredAt: '2026-03-01T10:00:00Z',
    details,
  };
}

const created = event('OrderCreated', 'order-service', { planCode: 'NOVA-M' });
const paid = event('PaymentCompleted', 'billing-service', { amount: '29.99' });

const timelines: Record<'ACTIVE' | 'REJECTED' | 'REFUNDED', EventView[]> = {
  ACTIVE: [
    created,
    paid,
    event('ServiceActivated', 'provisioning-service', { iccid: '89359010000000000039' }),
  ],
  REJECTED: [created, event('PaymentFailed', 'billing-service', { reason: 'CREDIT_CHECK_FAILED' })],
  REFUNDED: [
    created,
    paid,
    event('ActivationFailed', 'provisioning-service', { reason: 'NUMBER_RESERVED' }),
    event('RefundRequested', 'order-service', { reason: 'NUMBER_RESERVED' }),
    event('PaymentRefunded', 'billing-service', { amount: '29.99' }),
  ],
};

const histories: Record<'ACTIVE' | 'REJECTED' | 'REFUNDED', OrderStatus[]> = {
  ACTIVE: ['PENDING', 'PAID', 'ACTIVE'],
  REJECTED: ['PENDING', 'REJECTED'],
  REFUNDED: ['PENDING', 'PAID', 'FAILED', 'REFUNDED'],
};

export function orderIn(status: 'ACTIVE' | 'REJECTED' | 'REFUNDED'): OrderDetails {
  return {
    id: ORDER_ID,
    customerId: 'NT-100201',
    planCode: 'NOVA-M',
    phoneNumber: '0888123456',
    monthlyPrice: 29.99,
    status,
    createdAt: '2026-03-01T10:00:00Z',
    updatedAt: '2026-03-01T10:00:03Z',
    statusHistory: histories[status].map((value) => ({
      status: value,
      changedAt: '2026-03-01T10:00:00Z',
    })),
    timeline: timelines[status],
  };
}
