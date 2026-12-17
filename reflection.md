# Reflection

## Changing an Endpoint: one candidate per email

**1. Why does the duplicate check belong in the service, not the repository or the controller?**
The repository only answers questions about the data ("does a candidate with this email exist?"); it doesn't decide anything. The controller's job is HTTP: it turns an answer into a status code. "One candidate per email" is a rule of the app, so it goes in the service, where it applies no matter who calls `createCandidate`, whether that's this controller, another one, or a test.

**2. Does the rule also apply to PUT?**
My prediction was no, because only `createCandidate` checks the email and `updateCandidate` saves without checking. When I sent a PUT to my test candidate with `jan@example.com`, it returned 200, and two candidates had the same email. To fix it, `updateCandidate` should throw `DuplicateEmailException` when another candidate already has that email (for example with `existsByEmailIgnoreCaseAndIdNot(email, id)`, so a candidate can keep their own email), and the PUT method in the controller should catch it and return 409.

**3. Why 409 Conflict instead of 400 or 500?**
400 means the request itself is broken (bad JSON or a missing field), but this request is fine. 500 means the server failed, but nothing crashed. 409 means the request conflicts with what's already stored: that email belongs to someone else. The client can fix it by sending a different email.

## Adding Functionality: search by name and by email

Planning (Step 1): the URL is `/api/candidates/search/name/{name}`, and it uses GET because it only reads data. I changed the controller first and then the service. The repository got a derived query, and the model didn't change.

Why `/search/name/jan` returns 2 candidates: it matches Jan de Vries and Emma **Jan**sen, because "Containing" means the name only has to include "jan" somewhere.

For Step 5, I chose partial matching: `/api/candidates/search/email/{email}` uses `findByEmailContainingIgnoreCase`, so both `jan@example.com` and `example` work.

**1. With three (or four) GET endpoints, how does Spring know which method to call?**
Spring matches the HTTP method and the shape of the URL. `/{id}` only matches one segment after `/api/candidates`, while `/search/name/jan` has three segments, so they can't be confused. When two patterns could both match, the one with fixed words wins over the one with a variable. A path like `/{email}` would be ambiguous with `/{id}`, which is why the searches start with `/search/...`.

**2. What happens if a candidate's name is null?**
In the stream version, `c.getName().toLowerCase()` throws a `NullPointerException`, and the request fails with a 500. The derived query runs SQL (`where upper(name) like upper(?)`), and a NULL name simply doesn't match, so there's no crash. To prevent the crash in the stream version, filter out null names first (`c.getName() != null`), or make the name required in the model so it can never be null.

**3. When would you add a controller endpoint without a new service method?**
When an existing service method already returns what you need. For example, `GET /api/candidates/count` could return `candidateService.getAllCandidates().size()`, or a second URL could return the same data as an existing endpoint in a different form. The controller only changes how the answer is sent, not the rules.
