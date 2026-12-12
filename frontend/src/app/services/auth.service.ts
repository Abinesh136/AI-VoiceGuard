import { Injectable } from '@angular/core';
import { AuthUser } from '../models/voiceguard.models';

const AUTH_STORAGE_KEY = 'voiceguard_basic_auth';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private currentUser: AuthUser | null = null;

  getToken(): string | null {
    return sessionStorage.getItem(AUTH_STORAGE_KEY);
  }

  setCredentials(username: string, password: string): void {
    const token = btoa(`${username}:${password}`);
    sessionStorage.setItem(AUTH_STORAGE_KEY, token);
  }

  clear(): void {
    sessionStorage.removeItem(AUTH_STORAGE_KEY);
    this.currentUser = null;
  }

  setUser(user: AuthUser | null): void {
    this.currentUser = user;
  }

  getUser(): AuthUser | null {
    return this.currentUser;
  }

  isAdmin(): boolean {
    return this.currentUser?.roles?.includes('ROLE_ADMIN') ?? false;
  }
}
