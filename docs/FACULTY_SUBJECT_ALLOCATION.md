# Faculty Subject Allocation

Sign in as an administrator or department administrator. Select **Faculty Subject Allocation** in the sidebar or **Subject allocations** in Faculty Management.

## Assign a class

1. Select **Assign subject** and choose the academic year. Existing years come from assessment schemes and previous allocations. For a new session, choose **Enter a new year** and enter its starting year.
2. Choose a department, year of study, semester and subject. The list uses active, published subjects with their curriculum records.
3. Choose a division. The menu includes student and allocation records. Enter a new division if a class is still being set up. **All divisions** grants access across the subject.
4. Select a faculty member, check their workload and any other instructors already covering this class, then choose **Assign**.

Administrators can assign across departments. Department administrators can manage subjects and select faculty in the departments they administer. Existing visiting instructors appear on their classes. If a replacement is outside the available faculty list, an institution administrator can make the allocation.

**Access starts immediately.** The academic year groups workloads and distinguishes records. It does not schedule access or expire an allocation. Remove previous allocations when access should end.

## Update teaching responsibilities

- **Edit** changes the allocation. Use this for a change of division, subject or year.
- **Reassign** keeps the class and changes its instructor. The previous allocation is retired in the same transaction.
- **Remove** asks for confirmation, then deactivates the allocation. Recorded marks, attendance and audit history remain. Other active allocations and independent administrative permissions still apply.
- **Faculty workload** lists the number of active allocations and distinct subjects for the selected subject department and year. All divisions counts as one allocation. These are counts of responsibilities, not lecture hours.

An instructor cannot have overlapping divisions for the same subject and academic year. For example, A and Div A refer to the same division. All divisions overlaps every named division. Different instructors can share a class. Use Reassign to replace someone instead of adding a co-teacher.

## Marks and dual roles

| Dashboard | Who can save marks |
| --- | --- |
| Faculty → Official Grade Sheet | The assigned faculty member for each active subject and division allocation. |
| Department Admin → Department Marks | A department administrator with an active assignment for the subject's department, across all its divisions. |
| Institution Admin | Administration alone gives no marks entry permission. |

The server checks the entire roster on every submission. One out-of-scope student rejects the whole submission. Existing assessment scheme, topic and score validation still applies. The audit log records who saved each batch, including department administrators without a faculty profile.

### Use one account for both responsibilities

An institution administrator can grant the second role in either direction.

- **For an existing faculty member**, open **Departments & HODs**, choose **Dept Admin** for the department, then select the faculty account. Teaching allocations stay intact.
- **For an existing department administrator**, open **Faculty Management → Add faculty role**. Select the account and provide its teaching department, employee code and designation. Next, use **Faculty Subject Allocation** to assign classes. Use **Add Faculty Member** only to create a separate login.

The staff member should sign in again after a role grant. Choose the Faculty or Department Admin portal at login, or use the profile menu to switch without signing out. Faculty mode uses the teaching allocation. Department Admin mode uses department authority. Switching the dashboard never changes the roles stored on the account.

The app requests the selected role with `X-Active-Role`. The backend checks it against the authenticated account's database roles. API clients omitting this header retain their granted authorities. Department subject options come from `GET /api/v1/faculty/department-mark-subjects`. Both dashboards submit to `POST /api/v1/faculty/marks`.

## Integration

The admin board uses `GET /api/v1/admin/allocations`. Create with POST on that path, replace a record with PUT on `/{id}` and deactivate with DELETE on `/{id}`. Both write forms require `facultyUsername`, `subjectId`, `academicYear` and `division`. The existing `POST /api/v1/faculty/assign-subject` uses the same validation. Supply the year and division explicitly.

The service uses the existing `faculty_subject_assignments` table. It reactivates matching inactive records and logs changes in the existing audit log. Refresh the faculty dashboard to see changes.
