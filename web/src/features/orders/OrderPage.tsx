import { Skeleton, Stack } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useParams } from 'react-router-dom';
import { ApiError } from '../../api/http';
import { notificationsApi } from '../../api/notificationsApi';
import { ordersApi } from '../../api/ordersApi';
import { queryKeys } from '../../api/queryKeys';
import { EmptyState, ErrorState } from '../../components/States';
import { FINAL_STATUSES } from '../../types/order';
import { NotificationsCard } from './NotificationsCard';
import { OrderDetailsView } from './OrderDetailsView';

const POLL_INTERVAL_MS = 3_000;

export function OrderPage() {
  const { orderId = '' } = useParams();

  const order = useQuery({
    queryKey: queryKeys.order(orderId),
    queryFn: () => ordersApi.details(orderId),
    refetchInterval: (query) =>
      query.state.data && FINAL_STATUSES.includes(query.state.data.status)
        ? false
        : POLL_INTERVAL_MS,
  });

  const finished = order.data ? FINAL_STATUSES.includes(order.data.status) : false;
  const notifications = useQuery({
    queryKey: queryKeys.notifications(orderId),
    queryFn: () => notificationsApi.forOrder(orderId),
    enabled: Boolean(order.data),
    refetchInterval: (query) =>
      finished && (query.state.data?.length ?? 0) > 0 ? false : POLL_INTERVAL_MS,
  });

  if (order.isPending) {
    return (
      <Stack spacing={2}>
        <Skeleton variant="text" width={320} height={48} />
        <Skeleton variant="rounded" height={320} />
      </Stack>
    );
  }
  if (order.isError) {
    return order.error instanceof ApiError && order.error.problem.status === 404 ? (
      <EmptyState title="Order not found">There is no order with this id.</EmptyState>
    ) : (
      <ErrorState message="The order could not be loaded." onRetry={() => void order.refetch()} />
    );
  }

  return (
    <OrderDetailsView order={order.data}>
      <NotificationsCard
        notifications={notifications.data}
        isError={notifications.isError}
        onRetry={() => void notifications.refetch()}
      />
    </OrderDetailsView>
  );
}
