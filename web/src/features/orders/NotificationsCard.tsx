import { Card, CardContent, Chip, LinearProgress, Stack, Typography } from '@mui/material';
import { ErrorState } from '../../components/States';
import type { Notification } from '../../types/notification';
import { formatDateTime } from '../../utils/format';

interface NotificationsCardProps {
  notifications: Notification[] | undefined;
  isError: boolean;
  onRetry: () => void;
}

export function NotificationsCard({ notifications, isError, onRetry }: NotificationsCardProps) {
  return (
    <Card>
      <CardContent>
        <Typography variant="h6" gutterBottom>
          Notifications
        </Typography>
        {isError && <ErrorState message="Notifications could not be loaded." onRetry={onRetry} />}
        {!isError && !notifications && <LinearProgress />}
        {notifications?.length === 0 && (
          <Typography color="text.secondary">
            The customer is notified once the order reaches its final status.
          </Typography>
        )}
        <Stack spacing={2}>
          {notifications?.map((notification) => (
            <div key={notification.id}>
              <Stack direction="row" spacing={1} alignItems="center">
                <Chip
                  size="small"
                  label={notification.channel}
                  color="primary"
                  variant="outlined"
                />
                <Typography variant="body2" color="text.secondary">
                  to {notification.recipient} · {formatDateTime(notification.sentAt)}
                </Typography>
              </Stack>
              <Typography sx={{ mt: 0.5 }}>{notification.message}</Typography>
            </div>
          ))}
        </Stack>
      </CardContent>
    </Card>
  );
}
