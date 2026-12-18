import { CalendarCheck, CarFront, KeyRound, LayoutDashboard, Tags, UserCog, Users } from 'lucide-react';
import DashboardSidebarLayout from './DashboardSidebarLayout';

const LINKS = [
  { to: '/admin', label: 'Dashboard KPIs', icon: LayoutDashboard, end: true },
  { to: '/admin/vehicles', label: 'Fleet Vehicles', icon: CarFront },
  { to: '/admin/categories', label: 'Categories', icon: Tags },
  { to: '/admin/reservations', label: 'Reservations', icon: CalendarCheck },
  { to: '/admin/rentals', label: 'Rental Records', icon: KeyRound },
  { to: '/admin/customers', label: 'Customers', icon: Users },
  { to: '/admin/staff', label: 'Rental Staff', icon: UserCog },
];

export default function AdminLayout() {
  return (
    <DashboardSidebarLayout
      portalLabel="Admin Console"
      badgeColor="text-indigo-600"
      links={LINKS}
    />
  );
}
