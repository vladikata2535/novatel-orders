import { AppBar, Box, Button, Container, Stack, Toolbar, Typography } from '@mui/material';
import { NavLink, Outlet } from 'react-router-dom';

const links = [
  { to: '/orders/new', label: 'New order' },
  { to: '/orders', label: 'Orders', end: true },
  { to: '/events', label: 'Live events' },
];

export function AppLayout() {
  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default' }}>
      <AppBar position="sticky">
        <Toolbar sx={{ gap: 3, flexWrap: 'wrap' }}>
          <Typography variant="h6" component="div" sx={{ color: 'primary.main' }}>
            NovaTel Orders
          </Typography>
          <Stack direction="row" spacing={1} component="nav" aria-label="Main">
            {links.map((link) => (
              <Button
                key={link.to}
                component={NavLink}
                to={link.to}
                end={link.end}
                color="inherit"
                sx={{
                  color: 'text.secondary',
                  '&.active': { color: 'primary.main', bgcolor: 'grey.100' },
                }}
              >
                {link.label}
              </Button>
            ))}
          </Stack>
        </Toolbar>
      </AppBar>
      <Container maxWidth="lg" sx={{ py: 4 }}>
        <Outlet />
      </Container>
    </Box>
  );
}
