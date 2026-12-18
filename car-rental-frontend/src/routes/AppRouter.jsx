import { Navigate, Route, Routes } from 'react-router-dom';
import PublicLayout from '../layouts/PublicLayout';
import CustomerLayout from '../layouts/CustomerLayout';
import StaffLayout from '../layouts/StaffLayout';
import AdminLayout from '../layouts/AdminLayout';
import ProtectedRoute from './ProtectedRoute';
import PlaceholderPage from '../pages/PlaceholderPage';

export default function AppRouter() {
  return (
    <Routes>
      {/* Public routes */}
      <Route element={<PublicLayout />}>
        <Route path="/" element={<div className="max-w-7xl mx-auto px-4 sm:px-6 py-10"><PlaceholderPage title="Home Page" phase="Frontend Phase 4" /></div>} />
        <Route path="/vehicles" element={<div className="max-w-7xl mx-auto px-4 sm:px-6 py-10"><PlaceholderPage title="Fleet Catalog & Filters" phase="Frontend Phase 4" /></div>} />
        <Route path="/vehicles/:id" element={<div className="max-w-7xl mx-auto px-4 sm:px-6 py-10"><PlaceholderPage title="Vehicle Details & Reservation" phase="Frontend Phase 4" /></div>} />
        <Route path="/login" element={<div className="max-w-md mx-auto px-4 py-12"><PlaceholderPage title="Login Page" phase="Frontend Phase 3" /></div>} />
        <Route path="/register" element={<div className="max-w-lg mx-auto px-4 py-12"><PlaceholderPage title="Customer Registration" phase="Frontend Phase 3" /></div>} />
      </Route>

      {/* Customer portal */}
      <Route element={<ProtectedRoute allowedRoles={['CUSTOMER']} />}>
        <Route path="/customer" element={<CustomerLayout />}>
          <Route index element={<PlaceholderPage title="Customer Overview" phase="Frontend Phase 4" />} />
          <Route path="reservations" element={<PlaceholderPage title="My Reservations" phase="Frontend Phase 4" />} />
          <Route path="rentals" element={<PlaceholderPage title="Rental History" phase="Frontend Phase 4" />} />
          <Route path="profile" element={<PlaceholderPage title="My Profile" phase="Frontend Phase 4" />} />
        </Route>
      </Route>

      {/* Rental Staff portal */}
      <Route element={<ProtectedRoute allowedRoles={['STAFF', 'ADMIN']} />}>
        <Route path="/staff" element={<StaffLayout />}>
          <Route index element={<PlaceholderPage title="Pending Reservations Queue" phase="Frontend Phase 6" />} />
          <Route path="reservations" element={<PlaceholderPage title="All Reservations" phase="Frontend Phase 6" />} />
          <Route path="rentals" element={<PlaceholderPage title="Pickup & Return Operations" phase="Frontend Phase 6" />} />
          <Route path="maintenance" element={<PlaceholderPage title="Vehicle Maintenance Logs" phase="Frontend Phase 6" />} />
        </Route>
      </Route>

      {/* Admin console */}
      <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
        <Route path="/admin" element={<AdminLayout />}>
          <Route index element={<PlaceholderPage title="Admin Dashboard KPIs" phase="Frontend Phase 5" />} />
          <Route path="vehicles" element={<PlaceholderPage title="Fleet Vehicle Management" phase="Frontend Phase 5" />} />
          <Route path="categories" element={<PlaceholderPage title="Category Management" phase="Frontend Phase 5" />} />
          <Route path="reservations" element={<PlaceholderPage title="Reservation Monitoring" phase="Frontend Phase 5" />} />
          <Route path="rentals" element={<PlaceholderPage title="Rental Records" phase="Frontend Phase 5" />} />
          <Route path="customers" element={<PlaceholderPage title="Customer Accounts" phase="Frontend Phase 5" />} />
          <Route path="staff" element={<PlaceholderPage title="Rental Staff Management" phase="Frontend Phase 5" />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
