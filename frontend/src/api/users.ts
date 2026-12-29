import { api } from "./client";
import type {
  UserActiveRequest,
  UserCreateRequest,
  UserDto,
  UserUpdateRequest,
} from "./types";

export const listUsers = (teamId?: number) => {
  const query = teamId === undefined
    ? ""
    : `?teamId=${encodeURIComponent(teamId)}`;

  return api<UserDto[]>(`/api/hr/users${query}`);
};

export const getUser = (id: number) =>
  api<UserDto>(`/api/hr/users/${id}`);

export const createUser = (request: UserCreateRequest) =>
  api<UserDto>("/api/hr/users", {
    method: "POST",
    body: JSON.stringify(request),
  });

export const updateUser = (id: number, request: UserUpdateRequest) =>
  api<UserDto>(`/api/hr/users/${id}`, {
    method: "PUT",
    body: JSON.stringify(request),
  });

export const setUserActive = (id: number, request: UserActiveRequest) =>
  api<UserDto>(`/api/hr/users/${id}/active`, {
    method: "PATCH",
    body: JSON.stringify(request),
  });

export const deleteUser = (id: number) =>
  api<void>(`/api/hr/users/${id}`, {
    method: "DELETE",
  });
