import {
  Box,
  Card,
  Chip,
  LinearProgress,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ordersApi } from '../../api/ordersApi';
import { queryKeys } from '../../api/queryKeys';
import { EmptyState, ErrorState } from '../../components/States';
import { StreamIndicator } from '../../components/StreamIndicator';
import { useEventStream } from '../../hooks/useEventStream';
import type { EventView } from '../../types/order';
import { formatDateTime, humanize, shortId } from '../../utils/format';

const MAX_EVENTS = 200;
const POLL_INTERVAL_MS = 3_000;

const serviceColors: Record<string, 'primary' | 'secondary' | 'success' | 'info'> = {
  'order-service': 'primary',
  'billing-service': 'secondary',
  'provisioning-service': 'success',
};

function merge(current: EventView[], incoming: EventView[]): EventView[] {
  const known = new Set(current.map((event) => event.eventId));
  const fresh = incoming.filter((event) => !known.has(event.eventId));
  return [...fresh, ...current]
    .sort((a, b) => Date.parse(b.occurredAt) - Date.parse(a.occurredAt))
    .slice(0, MAX_EVENTS);
}

export function LiveFeedPage() {
  const [events, setEvents] = useState<EventView[]>([]);
  const onEvent = useCallback(
    (event: EventView) => setEvents((current) => merge(current, [event])),
    [],
  );
  const mode = useEventStream<EventView>({
    url: ordersApi.eventStreamUrl,
    eventName: 'event',
    onMessage: onEvent,
  });

  const recent = useQuery({
    queryKey: queryKeys.recentEvents,
    queryFn: ordersApi.recentEvents,
    refetchInterval: mode === 'polling' ? POLL_INTERVAL_MS : false,
  });

  useEffect(() => {
    if (recent.data) {
      setEvents((current) => merge(current, recent.data));
    }
  }, [recent.data]);

  return (
    <Stack spacing={3}>
      <Stack direction="row" spacing={2} alignItems="center" flexWrap="wrap" useFlexGap>
        <Box sx={{ flex: 1, minWidth: 260 }}>
          <Typography variant="h4">Live events</Typography>
          <Typography color="text.secondary">
            Events from every service as they reach Kafka, newest first. Run the demo script and
            watch the sagas unfold.
          </Typography>
        </Box>
        <StreamIndicator mode={mode} />
      </Stack>
      {recent.isError && events.length === 0 ? (
        <ErrorState message="Events could not be loaded." onRetry={() => void recent.refetch()} />
      ) : (
        <Card>
          {recent.isPending && <LinearProgress />}
          {!recent.isPending && events.length === 0 ? (
            <EmptyState title="Waiting for events">
              Place an order to see the first events.
            </EmptyState>
          ) : (
            <TableContainer>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Time</TableCell>
                    <TableCell>Event</TableCell>
                    <TableCell>Service</TableCell>
                    <TableCell>Order</TableCell>
                    <TableCell>Details</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {events.map((event) => (
                    <TableRow key={event.eventId}>
                      <TableCell sx={{ whiteSpace: 'nowrap' }}>
                        {formatDateTime(event.occurredAt)}
                      </TableCell>
                      <TableCell sx={{ fontWeight: 600, whiteSpace: 'nowrap' }}>
                        {humanize(event.eventType)}
                      </TableCell>
                      <TableCell>
                        <Chip
                          size="small"
                          variant="outlined"
                          color={serviceColors[event.sourceService] ?? 'default'}
                          label={event.sourceService}
                        />
                      </TableCell>
                      <TableCell>
                        <Link to={`/orders/${event.orderId}`}>{shortId(event.orderId)}</Link>
                      </TableCell>
                      <TableCell sx={{ color: 'text.secondary' }}>
                        {Object.entries(event.details)
                          .map(([name, value]) => `${humanize(name)}: ${value}`)
                          .join(' · ')}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </Card>
      )}
    </Stack>
  );
}
