export interface DailyUserStatistics {
  date: string;
  activeUsers: number;
  newUsers: number;
}

export interface UserStatistics {
  from: string;
  to: string;
  activeUsers: number;
  newUsers: number;
  days: DailyUserStatistics[];
}
