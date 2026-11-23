export interface PagedResult<T> {
  content: T[];
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface AdminAppointment {
  id: string;
  clientName: string;
  clientEmail?: string;
  clientPhone?: string;
  requestedServiceCodes: string[];
  startDateTime: string;
  endDateTime: string;
  assignedTherapistSubject?: string;
  assignedTherapistName?: string;
  comments?: string;
  source?: 'ONLINE' | 'WALK_IN' | 'PHONE_IN';
  status: 'REQUESTED' | 'ACCEPTED' | 'REJECTED' | 'CANCELLED' | 'COMPLETED' | 'UNATTENDED';
}

export interface AdminClient {
  id: string;
  firstName: string;
  lastName: string;
  emailAddress?: string;
  phoneAddress?: string;
}

export interface AdminTimeslot {
  id: string;
  therapistSubject?: string;
  therapistName?: string;
  serviceCodes: string[];
  startDateTime: string;
  endDateTime: string;
  status: 'PROPOSED' | 'ACCEPTED' | 'REJECTED';
}

export interface UpdateAdminTimeslotRequest {
  serviceCodes: string[];
  startDateTime: string;
  endDateTime: string;
}

export interface TherapistOption {
  subject: string;
  name: string;
}

export interface CreateAppointmentRequest {
  clientName: string;
  clientEmail: string;
  clientPhone: string;
  requestedServiceCodes: string[];
  startDateTime: string;
  endDateTime: string;
  therapistSubject: string;
  comments: string;
  source: 'WALK_IN' | 'PHONE_IN';
}
