import { Alert, Box, Card, CardContent, Stack, Typography } from '@mui/material';
import type { ReactNode } from 'react';
import { StatusChip } from '../../components/StatusChip';
import type { OrderDetails, OrderStatus } from '../../types/order';
import { formatDateTime, formatMoney, shortId } from '../../utils/format';
import { EventTimeline } from './EventTimeline';

const outcomes: Partial<
  Record<OrderStatus, { severity: 'success' | 'error' | 'warning'; text: string }>
> = {
  ACTIVE: { severity: 'success', text: 'The plan is active and the SIM card is ready.' },
  REJECTED: { severity: 'error', text: 'Billing rejected the payment. Nothing was charged.' },
  REFUNDED: {
    severity: 'warning',
    text: 'Activation failed after payment, so the payment was refunded.',
  },
};

interface OrderDetailsViewProps {
  order: OrderDetails;
  streamIndicator?: ReactNode;
  children?: ReactNode;
}

export function OrderDetailsView({ order, streamIndicator, children }: OrderDetailsViewProps) {
  const outcome = outcomes[order.status];
  return (
    <Stack spacing={3}>
      <Stack direction="row" spacing={2} alignItems="center" flexWrap="wrap" useFlexGap>
        <Typography variant="h4">Order {shortId(order.id)}</Typography>
        <StatusChip status={order.status} size="medium" />
        {streamIndicator}
      </Stack>
      {outcome && <Alert severity={outcome.severity}>{outcome.text}</Alert>}
      <Box
        sx={{
          display: 'grid',
          gap: 3,
          gridTemplateColumns: { xs: '1fr', md: '320px 1fr' },
          alignItems: 'start',
        }}
      >
        <Card>
          <CardContent>
            <Stack spacing={1.5}>
              <Field label="Customer" value={order.customerId} />
              <Field label="Phone number" value={order.phoneNumber} />
              <Field
                label="Plan"
                value={`${order.planCode} · ${formatMoney(order.monthlyPrice)}`}
              />
              <Field label="Placed" value={formatDateTime(order.createdAt)} />
              <Field label="Last change" value={formatDateTime(order.updatedAt)} />
              <Field
                label="Status history"
                value={order.statusHistory.map((change) => change.status).join(' → ')}
              />
            </Stack>
          </CardContent>
        </Card>
        <Stack spacing={3}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                Timeline
              </Typography>
              <EventTimeline events={order.timeline} />
            </CardContent>
          </Card>
          {children}
        </Stack>
      </Box>
    </Stack>
  );
}

function Field({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <Typography variant="body2" color="text.secondary">
        {label}
      </Typography>
      <Typography>{value}</Typography>
    </div>
  );
}
