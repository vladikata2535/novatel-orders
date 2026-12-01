import {
  Card,
  FormControl,
  InputLabel,
  LinearProgress,
  MenuItem,
  Select,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  Typography,
} from '@mui/material';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { ordersApi } from '../../api/ordersApi';
import { queryKeys } from '../../api/queryKeys';
import { EmptyState, ErrorState } from '../../components/States';
import { StatusChip } from '../../components/StatusChip';
import { ORDER_STATUSES, type OrderStatus } from '../../types/order';
import { formatDateTime, shortId } from '../../utils/format';

const PAGE_SIZES = [10, 20, 50];

function readStatus(value: string | null): OrderStatus | null {
  return ORDER_STATUSES.find((status) => status === value) ?? null;
}

export function OrdersPage() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const status = readStatus(searchParams.get('status'));
  const page = Math.max(Number(searchParams.get('page') ?? 0), 0);
  const size = PAGE_SIZES.includes(Number(searchParams.get('size')))
    ? Number(searchParams.get('size'))
    : 20;
  const params = { status, page, size };

  const orders = useQuery({
    queryKey: queryKeys.orders(params),
    queryFn: () => ordersApi.list(params),
    placeholderData: keepPreviousData,
    refetchInterval: 5_000,
  });

  const update = (changes: Record<string, string | null>) => {
    const next = new URLSearchParams(searchParams);
    Object.entries(changes).forEach(([key, value]) =>
      value === null ? next.delete(key) : next.set(key, value),
    );
    setSearchParams(next);
  };

  return (
    <Stack spacing={3}>
      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        justifyContent="space-between"
        alignItems={{ xs: 'flex-start', sm: 'center' }}
        spacing={2}
      >
        <div>
          <Typography variant="h4">Orders</Typography>
          <Typography color="text.secondary">
            Every subscription order and where it is now.
          </Typography>
        </div>
        <FormControl size="small" sx={{ minWidth: 200 }}>
          <InputLabel id="status-filter">Status</InputLabel>
          <Select
            labelId="status-filter"
            label="Status"
            value={status ?? ''}
            onChange={(event) => update({ status: event.target.value || null, page: null })}
          >
            <MenuItem value="">All statuses</MenuItem>
            {ORDER_STATUSES.map((option) => (
              <MenuItem key={option} value={option}>
                {option}
              </MenuItem>
            ))}
          </Select>
        </FormControl>
      </Stack>

      {orders.isError ? (
        <ErrorState message="Orders could not be loaded." onRetry={() => void orders.refetch()} />
      ) : (
        <Card>
          {orders.isFetching && <LinearProgress />}
          {orders.data && orders.data.content.length === 0 ? (
            <EmptyState title="No orders yet">
              Place an order or run the demo script to see it here.
            </EmptyState>
          ) : (
            <TableContainer>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Order</TableCell>
                    <TableCell>Customer</TableCell>
                    <TableCell>Plan</TableCell>
                    <TableCell>Phone</TableCell>
                    <TableCell>Status</TableCell>
                    <TableCell>Last change</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {orders.data?.content.map((order) => (
                    <TableRow
                      key={order.id}
                      hover
                      onClick={() => navigate(`/orders/${order.id}`)}
                      sx={{ cursor: 'pointer' }}
                    >
                      <TableCell sx={{ fontFamily: 'monospace' }}>{shortId(order.id)}</TableCell>
                      <TableCell>{order.customerId}</TableCell>
                      <TableCell>{order.planCode}</TableCell>
                      <TableCell>{order.phoneNumber}</TableCell>
                      <TableCell>
                        <StatusChip status={order.status} />
                      </TableCell>
                      <TableCell>{formatDateTime(order.updatedAt)}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
          <TablePagination
            component="div"
            count={orders.data?.totalElements ?? 0}
            page={orders.data ? page : 0}
            rowsPerPage={size}
            rowsPerPageOptions={PAGE_SIZES}
            onPageChange={(_, next) => update({ page: String(next) })}
            onRowsPerPageChange={(event) => update({ size: event.target.value, page: null })}
          />
        </Card>
      )}
    </Stack>
  );
}
