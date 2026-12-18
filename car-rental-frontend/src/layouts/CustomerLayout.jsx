import { CalendarCheck, CarFront, History, LayoutDashboard, User } from 'lucide-react';
import DashboardSidebarLayout from './DashboardSidebarLayout';

const LINKS = [
  { to: '/customer', label: 'Overview', icon: LayoutDashboard, end: true },
  { to: '/vehicles', label: 'Browse Vehicles', icon: CarFront },
  { to: '/customer/reservations', label: 'My Reservations', icon: CalendarCheck },
  { to: '/customer/rentals', label: 'Rental History', icon: History },
  { to: '/customer/profile', label: 'My Profile', icon: User },
];

export default function CustomerLayout() {
  return (
    <DashboardSidebarLayout
      portalLabel="Customer Portal"
      badgeColor="text-emerald-600"
      links={LINKS}
    />
  );
}
