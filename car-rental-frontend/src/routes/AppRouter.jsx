import { Navigate, Route, Routes } from 'react-router-dom';
import PublicLayout from '../layouts/PublicLayout';
import CustomerLayout from '../layouts/CustomerLayout';
import StaffLayout from '../layouts/StaffLayout';
import AdminLayout from '../layouts/AdminLayout';
import ProtectedRoute from './ProtectedRoute';
import PlaceholderPage from '../pages/PlaceholderPage';
import LoginPage from '../pages/public/LoginPage';
import RegisterPage from '../pages/public/RegisterPage';
import HomePage from '../pages/public/HomePage';
import VehiclesPage from '../pages/public/VehiclesPage';
import VehicleDetailPage from '../pages/public/VehicleDetailPage';
import CustomerOverviewPage from '../pages/customer/CustomerOverviewPage';
import CustomerReservationsPage from '../pages/customer/CustomerReservationsPage';
import CustomerRentalsPage from '../pages/customer/CustomerRentalsPage';
import CustomerProfilePage from '../pages/customer/CustomerProfilePage';

export default function AppRouter() {
  return (
    <Routes>
      {/* Public routes */}
      <Route element={<PublicLayout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/vehicles" element={<VehiclesPage />} />
        <Route path="/vehicles/:id" element={<VehicleDetailPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
      </Route>

      {/* Customer portal */}
      <Route element={<ProtectedRoute allowedRoles={['CUSTOMER']} />}>
        <Route path="/customer" element={<CustomerLayout />}>
          <Route index element={<CustomerOverviewPage />} />
          <Route path="reservations" element={<CustomerReservationsPage />} />
          <Route path="rentals" element={<CustomerRentalsPage />} />
          <Route path="profile" element={<CustomerProfilePage />} />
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
