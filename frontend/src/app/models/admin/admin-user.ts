export enum UserRole {
  USER = 'USER',
  ADMIN = 'ADMIN',
}

export const USER_ROLE_LABELS: Record<UserRole, string> = {
  [UserRole.USER]: 'User',
  [UserRole.ADMIN]: 'Admin',
};

export enum AccountStatus {
  ACTIVE = 'ACTIVE',
  DELETED = 'DELETED',
}

export const ACCOUNT_STATUS_LABELS: Record<AccountStatus, string> = {
  [AccountStatus.ACTIVE]: 'Active',
  [AccountStatus.DELETED]: 'Deleted',
};

export interface AdminUser {
  id: number;
  email: string;
  username: string | null;
  role: UserRole;
  providers: string[];
  isLocal: boolean;
  status: AccountStatus;
  createdAt: string;
  deletedAt: string | null;
}

export interface AdminUserFilter {
  search?: string;
  role?: UserRole;
  status?: AccountStatus;
}
