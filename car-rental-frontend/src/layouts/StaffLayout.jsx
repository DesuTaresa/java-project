import { CalendarCheck, ClipboardList, KeyRound, Wrench } from 'lucide-react';
import DashboardSidebarLayout from './DashboardSidebarLayout';

const LINKS = [
  { to: '/staff', label: 'Pending Queue', icon: ClipboardList, end: true },
  { to: '/staff/reservations', label: 'All Reservations', icon: CalendarCheck },
  { to: '/staff/rentals', label: 'Pickup & Returns', icon: KeyRound },
  { to: '/staff/maintenance', label: 'Maintenance', icon: Wrench },
];

export default function StaffLayout() {
  return (
    <DashboardSidebarLayout
      portalLabel="Staff Portal"
      badgeColor="text-amber-600"
      links={LINKS}
    />
  );
}
