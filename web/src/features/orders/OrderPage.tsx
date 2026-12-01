import { Skeleton, Stack } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { ApiError } from '../../api/http';
import { notificationsApi } from '../../api/notificationsApi';
import { ordersApi } from '../../api/ordersApi';
import { queryKeys } from '../../api/queryKeys';
import { EmptyState, ErrorState } from '../../components/States';
import { StreamIndicator } from '../../components/StreamIndicator';
import { useEventStream } from '../../hooks/useEventStream';
import { FINAL_STATUSES, type OrderDetails } from '../../types/order';
import { NotificationsCard } from './NotificationsCard';
import { OrderDetailsView } from './OrderDetailsView';

const POLL_INTERVAL_MS = 3_000;

export function OrderPage() {
  const { orderId = '' } = useParams();
  const queryClient = useQueryClient();

  const cached = queryClient.getQueryData<OrderDetails>(queryKeys.order(orderId));
  const streaming = !cached || !FINAL_STATUSES.includes(cached.status);
  const onSnapshot = useCallback(
    (snapshot: OrderDetails) => queryClient.setQueryData(queryKeys.order(orderId), snapshot),
    [queryClient, orderId],
  );
  const mode = useEventStream<OrderDetails>({
    url: ordersApi.orderStreamUrl(orderId),
    eventName: 'order',
    onMessage: onSnapshot,
    enabled: streaming,
  });

  const order = useQuery({
    queryKey: queryKeys.order(orderId),
    queryFn: () => ordersApi.details(orderId),
    refetchInterval: (query) =>
      mode === 'polling' && !(query.state.data && FINAL_STATUSES.includes(query.state.data.status))
        ? POLL_INTERVAL_MS
        : false,
  });

  const finished = order.data ? FINAL_STATUSES.includes(order.data.status) : false;
  const notifications = useQuery({
    queryKey: queryKeys.notifications(orderId),
    queryFn: () => notificationsApi.forOrder(orderId),
    enabled: finished,
    refetchInterval: (query) => ((query.state.data?.length ?? 0) > 0 ? false : POLL_INTERVAL_MS),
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
    <OrderDetailsView
      order={order.data}
      streamIndicator={finished ? undefined : <StreamIndicator mode={mode} />}
    >
      <NotificationsCard
        notifications={finished ? notifications.data : []}
        isError={notifications.isError}
        onRetry={() => void notifications.refetch()}
      />
    </OrderDetailsView>
  );
}
