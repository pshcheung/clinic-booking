import {AdminAppointment, PagedResult, TherapistOption} from './admin-workflow';

export interface ClientProfile {
  firstName: string;
  lastName: string;
  birthDate: string | null;
  gender: string;
  phoneNumber: string;
  addressLine1: string;
  addressLine2: string;
  city: string;
  province: string;
  emailAddress: string;
}

export interface ClientAppointmentRequest {
  requestedServiceCodes: string[];
  startDateTime: string;
  endDateTime: string;
  comments: string;
  therapistSubject?: string;
}

export type {AdminAppointment, PagedResult, TherapistOption};
