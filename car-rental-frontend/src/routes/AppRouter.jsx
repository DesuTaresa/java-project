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
import AdminDashboardPage from '../pages/admin/AdminDashboardPage';
import AdminVehiclesPage from '../pages/admin/AdminVehiclesPage';
import AdminCategoriesPage from '../pages/admin/AdminCategoriesPage';
import AdminReservationsPage from '../pages/admin/AdminReservationsPage';
import AdminRentalsPage from '../pages/admin/AdminRentalsPage';
import AdminCustomersPage from '../pages/admin/AdminCustomersPage';
import AdminStaffPage from '../pages/admin/AdminStaffPage';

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
          <Route index element={<AdminDashboardPage />} />
          <Route path="vehicles" element={<AdminVehiclesPage />} />
          <Route path="categories" element={<AdminCategoriesPage />} />
          <Route path="reservations" element={<AdminReservationsPage />} />
          <Route path="rentals" element={<AdminRentalsPage />} />
          <Route path="customers" element={<AdminCustomersPage />} />
          <Route path="staff" element={<AdminStaffPage />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
