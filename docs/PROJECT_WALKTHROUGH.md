# Candidate Portal: Project Walkthrough

This guide describes the user-facing Candidate Portal and connects the main screens to the API used by the React client. The screenshots show the actual running interface, including the candidate directory, candidate form, details dialog, edit form, delete confirmation, and combined-filter results. Candidate information visible in these screenshots is demonstration data.

For a compact, full-page visual reference, see [Candidate Portal UI Screenshots (PDF)](Candidate-Portal-UI-Screenshots.pdf).

## Start the application

1. Start Docker Desktop.
2. From the repository root, configure `.env` from `.env.example` with local database settings and a JWT secret.
3. Start PostgreSQL and the backend:

   ```powershell
   docker compose up -d postgres
   .\mvnw.cmd spring-boot:run
   ```

4. In a second terminal, start the frontend:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

5. Open `http://localhost:5173`. The React app calls the backend at `http://localhost:8081` by default.

## 1. Register an account

On the public authentication screen, choose **Create account**, enter a username and password, and submit the form. The browser checks username length (3–50) and registration password length (12–72). Spring validates the same request on the server, hashes the password with BCrypt, and creates the user.

Registration returns an access token and the frontend stores the session in `sessionStorage`. The app then opens the candidate workspace automatically; a separate login immediately after registration is not required.

![Candidate Portal account creation screen](screenshots/register-screen.png)

*Figure 1. Account creation screen captured from the running Vite app.*

## 2. Sign in

To demonstrate login separately, use **Log out** from the workspace, then return to the **Sign in** tab. Enter the username and password for the account and submit. A successful response contains a Bearer access token and expiration time. The UI stores it for the current browser session and loads the candidate list.

![Candidate Portal login screen](screenshots/login-screen.png)

*Figure 2. Login screen captured from the running Vite app.*

The frontend stores the token under `candidate-portal-session` in `sessionStorage`. Requests to candidate endpoints include it in the `Authorization` header. Logging out clears the browser session; there is no separate logout API endpoint.

## 3. Add a candidate

From the candidate workspace, click **Add candidate**. Fill the required first name, last name, email, and 10-digit phone number. Location, current title, experience, skills, and summary are available as additional profile details. Skills are entered as comma-separated text and converted into a JSON list when submitted. The summary counter shows the 400-word maximum.

Click **Add candidate** to send `POST /api/candidates`. The API validates the request, checks the email, persists the candidate and skills, and returns the created profile. The interface closes the dialog, displays a success notice, and reloads the first result page.

![Add candidate form](screenshots/candidate-add-form.png)

*Figure 3. Candidate creation form in the running application.*

![Candidate directory](screenshots/candidate-directory-demo.png)

*Figure 4. Candidate directory with a success notice and candidate rows.*

## 4. View candidate information

Use the eye action on a candidate row. The UI sends `GET /api/candidates/{id}`, shows a loading state while it waits, then opens a read-only details dialog. The dialog displays email, phone, location, experience, skills, summary, and created/updated timestamps.

![Candidate details](screenshots/candidate-details-demo.png)

*Figure 5. Read-only candidate details dialog.*

## 5. Update a candidate

Use the edit action in the row. The form is populated with the existing profile. Change only the fields that need updating and save. The UI sends `PATCH /api/candidates/{id}`. The backend applies supplied non-null fields; omitted fields remain unchanged. For optional text fields, clearing the input sends an empty string. Leaving experience blank keeps the existing value because null means “not supplied” in the current patch model.

After a successful response, the dialog closes, a confirmation notice appears, and the list reloads.

![Edit candidate form](screenshots/candidate-edit-form.png)

*Figure 6. Edit form populated with the candidate's current information.*

## 6. Delete a candidate

Use the delete action in a row. The browser asks for confirmation before sending `DELETE /api/candidates/{id}`. On success, the API returns 204, the UI displays a notice, and the current page is refreshed.

![Delete candidate confirmation](screenshots/candidate-delete-confirmation.png)

*Figure 7. Browser confirmation shown before the delete request is sent.*

## 7. Search and combine filters

The **Find candidates** form supports these criteria:

| Input | Behavior |
| --- | --- |
| Search text | Partial, case-insensitive search over first/last name, email, title, and location |
| Location | Partial, case-insensitive match |
| Current title | Partial, case-insensitive match |
| Skill | Case-insensitive exact skill match |
| Minimum / maximum experience | Inclusive numeric range |

Enter any combination and click **Search**. The frontend sends the non-empty values together to `GET /api/candidates`; page numbering starts at zero and the UI requests 10 results at a time. The backend combines different criteria with AND; the fields inside general search text are combined with OR. **Clear filters** resets the criteria.

![Candidate search with multiple criteria](screenshots/candidate-multi-filter-results.png)

*Figure 8. Directory showing multiple active criteria and the matching result.*

## API flow reference

| User action | API request |
| --- | --- |
| Register | `POST /api/auth/register` |
| Sign in | `POST /api/auth/login` |
| Load/search directory | `GET /api/candidates?page=0&size=10&...` |
| Add profile | `POST /api/candidates` |
| View profile | `GET /api/candidates/{id}` |
| Edit profile | `PATCH /api/candidates/{id}` |
| Delete profile | `DELETE /api/candidates/{id}` |

All candidate requests require `Authorization: Bearer <accessToken>`. Registration and login are public.

## Source files behind the flow

- `frontend/src/App.jsx`: `submitAuth`, `loadCandidates`, `startCreate`, `viewCandidate`, `startEdit`, `saveCandidate`, `deleteCandidate`, `applyFilters`, and `signOut`.
- `src/main/java/com/recruitment/candidateportal/auth/controller/AuthController.java` and `auth/service/AuthService.java`: registration and login endpoints/business logic.
- `src/main/java/com/recruitment/candidateportal/candidate/controller/CandidateController.java`: candidate routes, request validation, and pagination.
- `src/main/java/com/recruitment/candidateportal/candidate/service/CandidateService.java`: persistence, partial updates, duplicate checking, and combined search specifications.
