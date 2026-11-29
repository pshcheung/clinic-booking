export interface ManagerEmployee {
  id: string; subject?: string; firstName?: string; lastName?: string; emailAddress?: string;
  contactPhoneNumber?: string; gender?: string; birthDate?: string; addressLine1?: string;
  addressLine2?: string; city?: string; province?: string; status?: string;
  yearsOfExperience?: number; description?: string; specializations: string[];
  applicationAccessEnabled?: boolean | null; applicationAccessHistory?: ApplicationAccessAuditEntry[];
}

export interface ManagerClient {
  id: string; subject?: string; firstName?: string; lastName?: string; emailAddress?: string;
  contactPhoneNumber?: string; gender?: string; birthDate?: string; addressLine1?: string;
  addressLine2?: string; city?: string; province?: string; status?: string;
  applicationAccessEnabled?: boolean | null; applicationAccessHistory?: ApplicationAccessAuditEntry[];
}

export interface ApplicationAccessAuditEntry { enabled: boolean; comment: string; updatedBy?: string; updatedAt: string; }
export interface ApplicationAccessAction { kind: 'employee' | 'client'; person: ManagerEmployee | ManagerClient; enabled: boolean; }

export interface ManagerBusinessReport {
  startDate: string; endDate: string; appointmentCount: number; uniqueClients: number;
  completedCount: number; cancelledCount: number; requestedCount: number;
  appointmentsByStatus: Record<string, number>; appointmentsByService: Record<string, number>;
  appointmentsByTherapist: Record<string, number>;
}

export interface ManagerEmployeePage {
  content: ManagerEmployee[]; number: number; size: number; totalElements: number; totalPages: number;
}

export interface ManagerEmployeeUpdate {
  firstName: string; lastName: string; emailAddress: string; contactPhoneNumber: string;
  gender: string; birthDate: string | null; addressLine1: string; addressLine2: string;
  city: string; province: string; yearsOfExperience: number; description: string;
  specializations: string[];
}
