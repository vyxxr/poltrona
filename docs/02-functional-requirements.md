# 02. Functional requirements

Priority: **M** = Must (MVP) · **S** = Should · **C** = Could

## Account

Buying **does not require login** ([ADR 0014](adr/0014-guest-checkout.md)). The account is used to see the purchase history.

### FR00: Guest checkout (M)
As a visitor, I want to reserve and buy without creating an account.
- [ ] When starting a reservation without a token, the frontend obtains a **guest token** (`role = GUEST`, valid for 2h).
- [ ] The guest can reserve, change seats, cancel and pay, just like a user.
- [ ] At most **1 pending reservation per guest per showtime** (BR03).
- [ ] Guest token creation and reservation creation have a **per-IP rate limit** in the BFF.

### FR01: User registration (M)
As a visitor, I want to create an account with name, email and password.
- [ ] Password with at least 8 characters, stored as a hash (BCrypt).
- [ ] If the email already exists (active or pending), the response **does not reveal** it: an email is sent to the address explaining how to sign in or complete the registration.
- [ ] The account only becomes `ACTIVE` after **verifying the email** (link sent by email).

### FR01.1: Automatic registration on purchase (M)
As the system, I must create a simple registration from the email provided at purchase.
- [ ] If the email does not exist, a `PENDING_VERIFICATION` user is created, without a password.
- [ ] If the email already exists, the purchase is associated with the email, **without signing anyone in** to the existing account.
- [ ] The response to the buyer is the same in both cases (no account enumeration).

### FR01.2: Complete registration (M)
As a guest, I want to complete my registration through the link received by email.
- [ ] The link contains a **single-use** token, valid for **72h**.
- [ ] When using the link, the person provides name and password; the user becomes `ACTIVE`.
- [ ] Expired or already used link → clear message and an option to resend.
- [ ] After completing, previous purchases made with that email appear in "Minhas reservas" (My reservations).

### FR02: Login (M)
As a user, I want to sign in with email and password.
- [ ] Only `ACTIVE` users can sign in.
- [ ] Valid credentials produce a JWT with a defined validity (see NFRs).
- [ ] Invalid credentials return a generic error (does not reveal whether the email exists).

## Movies and showtimes

### FR03: List now-playing movies (M)
As a visitor, I want to see the movies now playing.
- [ ] Shows poster, title, age rating, runtime and genres.
- [ ] Shows only movies with future showtimes on sale (BR24).
- [ ] Filter by cinema and by date (today and the next 6 days).
- [ ] Footer with the TMDB attribution ([ADR 0016](adr/0016-movie-catalog-via-tmdb.md)).

### FR03.1: See a movie's showtimes (M)
As a visitor, I want to see a movie's showtimes to choose the day and time.
- [ ] Movie page with synopsis and showtimes grouped by **date → cinema → time**.
- [ ] Each showtime shows room, format (2D/3D), audio (dubbed/subtitled) and full price.
- [ ] Showtimes that have already started are not shown (BR09); sold-out showtimes are shown disabled.

### FR04: See the seat map (M)
As a visitor, I want to see the room as a drawing and the status of each seat for the chosen showtime ([ADR 0017](adr/0017-grid-based-seat-map.md)).
- [ ] The **screen** appears at the top; rows are identified by letter (A, B, C...) on the sides; aisles appear as empty spaces.
- [ ] Each seat appears as **available**, **selected**, **held** or **sold**, with a legend.
- [ ] **Wheelchair** and **companion** seats have their own icon; when selecting them, a priority-use notice appears (BR23).
- [ ] The buyer selects up to **4 seats** by clicking; a fifth click shows the limit notice.
- [ ] A summary below the map lists the selected seats and the partial total.
- [ ] The map is refreshed periodically, without reloading the page and without losing the selection (MVP: *polling*; future: SSE/WebSocket). If a selected seat becomes unavailable, it is removed from the selection with a notice.
- [ ] Accessible: navigable by keyboard and screen reader (NFR41).
- [ ] On mobile, the map has its own horizontal scroll and zoom buttons.

### FR04.1: Choose ticket type (M)
As a buyer, I want to choose full price or half price for each seat.
- [ ] After selecting the seats, each one has the option **Inteira** (Full price) or **Meia** (Half price) (default: full price).
- [ ] The total is recalculated immediately, but the final amount is always calculated in the backend (BR08, BR12).
- [ ] When choosing half price, a notice appears that the document will be required at the entrance (BR22).

### FR14: Synchronize movies with TMDB (M)
As the system, I must keep the now-playing movies up to date.
- [ ] Synchronizes at startup and once a day (`now_playing`, `region=BR`, `language=pt-BR`).
- [ ] *Upsert* by `tmdbId`; movies that left the list get `inTheaters = false` (BR24).
- [ ] A TMDB failure does not stop the system: the local catalog keeps being used (NFR42).
- [ ] Without `TMDB_API_KEY`, the fixed movie list (fixture) is used.

### FR15: Generate the showtime schedule (M, development only)
As a developer, I want showtimes generated automatically for the now-playing movies.
- [ ] Generates showtimes for the **next 7 days** in all seeded rooms, respecting BR20.
- [ ] Varies format, audio and times (e.g. 2 pm to 10 pm); price by format (e.g. 2D R$ 36, 3D R$ 44).
- [ ] Includes a high-demand **preview screening** showtime, used in load tests.
- [ ] Idempotent: running it again does not duplicate showtimes.
- [ ] Active only in the `demo-schedule` profile.

## Reservation

### FR05: Reserve seats (M)
As a buyer, I want to select seats and reserve them.
- [ ] Only **available** seats can be reserved.
- [ ] Maximum of **4 seats** per reservation.
- [ ] The reservation is **atomic**: if any seat is no longer available, none is reserved.
- [ ] A buyer can have at most **1 pending reservation per showtime**.
- [ ] Each seat in the reservation has a ticket type (full price/half price).
- [ ] When reserving, the seats show as **held** to other users.

### FR06: Hold deadline (M)
As a buyer, I want to know how much time I have to pay.
- [ ] The reservation expires **10 minutes** after it is created.
- [ ] The frontend shows a countdown.

### FR07: Automatic expiration (M)
As the system, I must release seats from unpaid reservations.
- [ ] Pending reservations past their hold deadline become **expired**.
- [ ] The seats go back to **available**.
- [ ] Trying to pay an expired reservation returns an error.

### FR08: Cancel a pending reservation (M)
As a buyer, I want to give up a reservation before paying.
- [ ] Only the buyer's own **pending** reservations can be cancelled.
- [ ] The seats go back to **available** immediately.

### FR08.1: Change seats (M)
As a buyer, I want to swap the chosen seats before paying.
- [ ] The reservation is **not editable**: the **"Alterar assentos"** (Change seats) button cancels the current reservation (FR08) and goes back to the map.
- [ ] The previous seats become available immediately.
- [ ] The new selection creates a **new reservation** (FR05), with a new 10-minute hold deadline.
- [ ] If a payment was started, it is cancelled in Stripe along with the reservation (BR11).

## Payment and ticket

### FR09: Pay a reservation by card via Stripe (M)
As a buyer, I want to pay the reservation by card to secure my tickets.
- [ ] Payment via **Stripe in test mode** (see [ADR 0008](adr/0008-payments-with-stripe.md)).
- [ ] **Guests provide their email** before paying (with confirmation, to avoid typos); signed-in users use the account email. The email is saved on the reservation (`buyerEmail`), triggers FR01.1 and goes to Stripe as `receipt_email`.
- [ ] The card form is Stripe's **Payment Element**, inside the reservation screen (the countdown stays visible).
- [ ] Card data **never** goes through our backend.
- [ ] The amount is **authorized** and then **captured**; a buyer who authorized within the hold deadline **always** gets the reservation confirmed, even if the notification arrives after the deadline (BR10/BR11).
- [ ] Confirmation never trusts the frontend's response: the backend **queries Stripe** (after the payment in the frontend, via webhook or in the expiration routine) before capturing.
- [ ] Payment approved and captured: reservation → **confirmed**, seats → **sold**.
- [ ] Payment declined (e.g. card `4000 0000 0000 0002`): the reservation stays **pending** and the buyer can try again within the hold deadline. The deadline is **not** renewed (BR13).
- [ ] Support for 3D Secure authentication (test card `4000 0027 6000 3184`).
- [ ] Repeating the payment request **does not create** a new PaymentIntent: it reuses the reservation's one.
- [ ] Without Stripe keys configured, the system uses the **fake gateway** (`fake-payment` profile).

### FR09.1: Process Stripe webhooks (M)
As the system, I must react to Stripe notifications.
- [ ] Signature (`Stripe-Signature`) validated; invalid requests → `400`.
- [ ] Handled events: `payment_intent.amount_capturable_updated`, `payment_intent.payment_failed`, `payment_intent.canceled`, `payment_intent.succeeded`.
- [ ] Each `event.id` is processed **only once** (Stripe may resend).
- [ ] Responds `2xx` quickly; internal failures return `5xx` so Stripe retries.

### FR10: Generate ticket (M)
As the system, I must generate a ticket for each purchased seat.
- [ ] Generated **asynchronously** after confirmation.
- [ ] PDF ticket with movie, age rating, cinema, room, date/time, format/audio, seat, ticket type (with the half-price notice, BR22), buyer email and a unique code (QR code).
- [ ] PDF stored in S3 (MiniStack).

### FR11: Send tickets by email (M)
As a buyer, I want to receive my tickets by email.
- [ ] Sent when **all** PDFs of the reservation are ready (`TicketsIssued` event).
- [ ] Email with the PDFs **attached**, a purchase summary and, for `PENDING_VERIFICATION` users, the **"Complete seu cadastro"** (Complete your registration) link.
- [ ] Sent via SMTP; in the local environment, visible in **MailDev**.
- [ ] The confirmation screen shows the destination email, partially masked (`m***@email.com`).
- [ ] A sending failure is retried (queue + DLQ) and does not undo the purchase.

### FR12: My reservations and tickets (M)
As a user (`ACTIVE`), I want to see my reservations and tickets.
- [ ] Lists the reservations made with my verified email, including those made as a guest.
- [ ] Lists reservations with their status (pending, confirmed, expired, cancelled).
- [ ] Pending reservations show the remaining time and the pay button.
- [ ] Confirmed reservations show the tickets and the **Ver recibo** (View receipt) link (Stripe's `receipt_url`).

### FR13: Download ticket (M)
As a user, I want to download my ticket PDF from the "Minhas reservas" (My reservations) area.
- [ ] Guests access their tickets **through the email** (FR11).
- [ ] Only the ticket owner can download it.
- [ ] Download via an S3 pre-signed URL with a short validity.

## Open questions

None at the moment.
