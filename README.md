# Gym CRM – Thymeleaf test frontend

This Java 21 application uses the REST API on the gym-crm feature/rest branch.

## Run locally

1. Start the gym-crm backend on port 8080 with your usual database settings.
2. Run `mvn clean compile exec:java` from the directory containing the frontend pom.xml, or run com.gym.frontend.Main in IntelliJ.
3. Open http://127.0.0.1:8081/ in your browser. In GitHub Codespaces, run both projects in the same codespace and forward port 8081 privately.

The gym.api system property defaults to http://127.0.0.1:8080/api and ui.port defaults to 8081.

## Try it out

Register a trainer and select a specialization. The dropdown assumes the default database IDs for Fitness (1), Yoga (2) and Pilates (3). The training types endpoint requires authentication.

Register a trainee. Save each generated password when it appears, as you will only see it once. Sign in as the trainee, select the trainer, save the list and add a session. Check the session lists in both accounts and open the API log at the bottom of the page.

Use test data only. Changes affect the backend database. Deleting a trainee also deletes their sessions. The frontend stores the password in the server session for HTTP Basic authentication until sign-out or 15 minutes of inactivity. Local HTTP traffic is unencrypted.
