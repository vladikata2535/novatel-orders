import { Chip, type ChipProps } from '@mui/material';
import type { OrderStatus } from '../types/order';

const colors: Record<OrderStatus, ChipProps['color']> = {
  PENDING: 'default',
  PAID: 'info',
  ACTIVE: 'success',
  REJECTED: 'error',
  FAILED: 'warning',
  REFUNDED: 'warning',
};

interface StatusChipProps {
  status: OrderStatus;
  size?: ChipProps['size'];
}

export function StatusChip({ status, size = 'small' }: StatusChipProps) {
  return <Chip label={status} color={colors[status]} size={size} />;
}
