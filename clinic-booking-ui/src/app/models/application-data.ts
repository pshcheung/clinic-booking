export interface ApplicationData {
  title: string;
  version: string;
  organizationCode: string;
  availableServices: ApplicationService[];
}

export interface ApplicationService {
  code: string;
  name: string;
  description: string;
  minimumDuration: number;
  clientRateCode: string;
  therapistRateCode: string;
}
