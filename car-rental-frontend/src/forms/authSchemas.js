import { z } from 'zod';
import { todayIso } from '../utils/formatters';

export const loginSchema = z.object({
  email: z.string().trim().min(1, 'Email is required').email('Enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
});

export const registerSchema = z
  .object({
    fullName: z.string().trim().min(2, 'Full name is required').max(120, 'Max 120 characters'),
    email: z.string().trim().email('Enter a valid email address').max(150, 'Max 150 characters'),
    password: z
      .string()
      .min(8, 'Password must be at least 8 characters')
      .max(72, 'Max 72 characters'),
    confirmPassword: z.string().min(1, 'Please confirm your password'),
    phone: z.string().trim().min(5, 'Phone number is required').max(25, 'Max 25 characters'),
    driverLicenseNumber: z
      .string()
      .trim()
      .min(3, 'Driver license number is required')
      .max(50, 'Max 50 characters'),
    licenseExpiryDate: z
      .string()
      .min(1, 'License expiry date is required')
      .refine((val) => val >= todayIso(), 'Driver license must not be expired'),
    address: z.string().trim().min(5, 'Address is required').max(255, 'Max 255 characters'),
  })
  .refine((data) => data.password === data.confirmPassword, {
    path: ['confirmPassword'],
    message: 'Passwords do not match',
  });
