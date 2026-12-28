export type StaffWorkspace = 'DEPT_ADMIN' | 'FACULTY'

export function staffWorkspaces(roles: readonly string[]): StaffWorkspace[] {
  if (roles.includes('ROLE_ADMIN') || roles.includes('ROLE_STUDENT')) return []
  return (['DEPT_ADMIN', 'FACULTY'] as const).filter(role => roles.includes('ROLE_' + role))
}

export function loginRole(roles: readonly string[], preferred?: string) {
  if (roles.includes('ROLE_ADMIN')) return 'ADMIN'
  const workspaces = staffWorkspaces(roles)
  return workspaces.find(r => r === preferred) ?? workspaces.at(0) ?? 'STUDENT'
}
