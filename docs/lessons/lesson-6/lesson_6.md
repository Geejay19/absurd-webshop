# 06.1 - Authentication - Service Based Software Development

## Page 1

```text
06  - Authentication

     What this lesson covers

  This lesson has two halves. First you secure the shop: anyone can browse, customers can register
  and log in, but only an admin can change the catalogue — built with JWT and Spring Security and a

  real users table, with a role on every account. Then you test it, turning your Bruno collection into a
  suite that proves the contract — and the new rules — actually hold. This file is the theory for the
  security half. (Testing your logic from the inside — with JUnit, Mockito and MockMvc — is a separate
  discipline you'll meet later in the course; this lesson secures and tests from the outside.)

     One housekeeping change first

  From this lesson on, your API lives under an /api/v1 prefix — /api/v1/products rather than
  /products. It's a common convention for namespacing an API, and everything that follows — the

  auth endpoints, the tests, and the later lessons — assumes it. You'll make that one-line move at the
  very start of the first practical (Users, Registration and Login), before anything comes to depend on it.

Your webshop has a problem it has been quietly ignoring since the very first endpoint. Anyone who
can reach it can do anything to it. A stranger can POST a product. A stranger can DELETE your
entire catalogue of canned unicorn meat. The service has no idea who is talking to it and, so far,

hasn't cared. That was fine while you were the only consumer and the only audience was Bruno on
your own machine. It stops being fine the moment the service is reachable by anyone who isn't you
— which, on a VM with a public IP, it already is.

This lesson is about teaching your service to ask one simple question before it does anything
destructive: who are you, and can you prove it?

Why  a service needs authentication

There are two different questions hiding in the word "security", and it is worth pulling them apart
before you write a line of code.

Authentication is who are you? The consumer makes a claim — "I am the warehouse admin" — and

backs it with proof. A password, a token, something only the real warehouse admin would have.
```

## Page 2

```text
Authorisation is what are you allowed to do? Once the service believes who you are, it decides
whether you get to do the thing you're asking for.

This lesson does both, and they map cleanly onto two roles. Authentication you'll handle with JWT
— prove who you are. Authorisation you'll handle with a role on each account: every user is either a
customer (USER) or an admin (ADMIN). Anyone, logged in or not, may browse. A customer may

register, log in and look around the shop. But only an admin may change the catalogue — add a
product, edit a price, retire the slightly used wizard hat. A customer who tries is turned away at that
one door, even though their login is perfectly valid.

  Request                   Anonymous   Customer    Admin

  Browse — GET              ✓           ✓           ✓

  Manage — POST / PUT / DELETE 401      403         ✓

     401 is not 403

  These two rejections look alike and mean opposite things. 401 Unauthorised means I don't know

  who you are — no token, or a broken one. 403 Forbidden means I know exactly who you are, and you
  still may not do this — a valid customer token reaching for an admin-only action. The first is an
  authentication failure, the second an authorisation failure. Watching your own service hand back a
  401, then a 403, then finally let an admin through is the clearest way to feel the gap between the two
  words.

The whole idea fits a picture you already know — a bouncer on a door. Checking your ID is one

thing; deciding whether you're allowed in the back room is another:
```

## Page 3

```text
Authentication is the ID check at the door. Authorisation is whether your ID gets you into the VIP Area
— a customer's valid token still earns a 403 there.

The options, briefly

You are not the first person to need this, and the industry has settled on a small handful of
approaches.

API keys are the simplest: a long secret string the consumer sends with every request. Easy to

issue, easy to leak, and they carry no information about who the caller is — only that they hold a
valid key. Fine for machine-to-machine access, weak for representing users.

OAuth2 is the heavyweight. It's the protocol behind "Log in with Google" and the standard for
letting one application act on a user's behalf in another. It is genuinely powerful and genuinely

involved — authorisation servers, scopes, grant types, redirect flows. It is the right answer at
industrial scale and far more than this shop needs.
```

![](lesson-06-assets/06.1-page-03-image-01.png)

## Page 4

```text
JWT — JSON Web Tokens — sits in the productive middle, and it's what you'll use. The consumer
logs in once, the service hands back a signed token, and the consumer presents that token on
every subsequent request. The token itself carries who the user is, so the service doesn't have to
remember anything between requests. That last property is the one that matters most here, and it's

worth dwelling on.

     OAuth2 and JWT are not rivals

  They often turn up together — many OAuth2 systems issue JWTs as their tokens. Choosing JWT
  here isn't choosing against OAuth2; it's choosing the part you need (a self-contained, verifiable token)
  without the part you don't (a full delegated-authorisation protocol). The DevOps and later courses are
  where the heavier machinery earns its place.

What  is actually in a JWT

A JWT looks like one long opaque string, but it's three parts joined by dots:
 header.payload.signature. Each of the first two is just JSON that's been Base64-encoded. The
third is a cryptographic signature over the first two.

     A token, taken apart

  A real token is one unbroken string. Decoded, the three parts read like this:

   // header — what kind of token and how it's signed
   { "alg": "HS256", "typ": "JWT" }

   // payload — the claims: who this is, what they may do, and when it expires
   { "sub": "warehouse_admin", "role": "ADMIN", "iat": 1718000000, "exp": 1718003600 }
   // signature — HMAC-SHA256 over (header + payload) using the server's secret key
   // not human-readable; it's what makes the token tamper-evident

  The sub ("subject") claim is the username; role is what they're allowed to do — USER or ADMIN.

  iat is issued-at and exp the expiry, both Unix timestamps. Those claims are all this course needs:
  who you are, what you may do, and a token that doesn't live forever. The role travelling inside the
  token is what lets the service decide a customer's 403 from an admin's success without any extra
  lookup.

The single most important thing to understand about that payload is what it is not.
```

## Page 5

```text
     Inspecting JWTs

  Most OAuth and OpenID Connect providers issue JWTs (JSON Web Tokens) as access tokens or ID

  tokens.
  You can inspect the contents of a JWT using:

    https://jwt.io

  JWT.io allows you to:

    Decode JWT headers and payloads

    Inspect claims such as sub, aud, iss, and exp
    Verify signatures when the public key is available

    Learn how JWTs are structured

  Important: Never paste production tokens containing sensitive information into online tools.

     A JWT is signed, not secret

  The payload is Base64-encoded, not encrypted. Anyone holding the token can decode and read it —
  paste one into a viewer and the claims are right there in plain text. The signature doesn't hide the
  contents; it proves they haven't been changed. So never put anything sensitive in a token: no
  passwords, no secrets. Treat the payload as public information that happens to be tamper-evident.

How  a JWT  is verified

Here's the elegant part. When your service issues a token, it signs the header and payload with a
secret key that only the service knows. The signature is the result.

When a token comes back on a later request, the service recomputes the signature over the header
and payload using that same secret, and compares it to the signature attached to the token. If they

match, two things are true at once: the token was issued by this service (nobody else has the key),
and nothing in it has been altered (any change would break the signature). If they don't match — or
the token has expired — it's rejected.

Notice what the service did not have to do: look anything up. It didn't consult a database, didn't
check a session store, didn't phone anyone. The token carried everything needed to verify it, and

the secret key was already in memory. Verification is pure computation.
```

## Page 6

```text
     The signing secret is a teaching simplification

  You'll put the signing key in application.properties this lesson, the same pragmatic shortcut as

  your database password. That is fine for learning and wrong for production, where the key belongs in
  an environment variable or a secrets manager and would never sit in a file in your repository. If that
  key leaks, anyone can forge tokens for any user. Flagging it now so you don't carry the habit forward.

Why  this fits REST

Cast your mind back to the second lesson, where statelessness was one of the REST constraints:

each request carries everything the server needs, and the server holds no conversation state
between requests. The old alternative — server-side sessions — means the server remembers you
after you log in, storing a little record of "this session belongs to warehouse_admin" and matching
it up on every request. That works, but the memory has to live somewhere, and it has to be shared

if you ever run more than one copy of your service.

A JWT sidesteps all of it. The proof of who you are travels with the request, in a header, every single
time. The server stays stateless — it verifies the token and moves on, remembering nothing. That is
the same property that made REST scale, applied to authentication. It's why JWT and REST are
such a natural pairing, and why you're reaching for it rather than sessions.

The two models side by side — the server keeping a little memory of you versus the proof riding

along on every request:
```

## Page 7

```text
Sessions: the server remembers, and has to look you up. JWT: the request carries its own proof, and
the server just checks the signature.

Where  the credentials live
```

![](lesson-06-assets/06.1-page-07-image-01.png)

## Page 8

```text
To check a password at login, you need somewhere to keep users. You're going to build a real
 User entity and a users table — the same JPA patterns you already know (@Entity, a repository
interface, Hibernate creating the table from the class), now pointed at people instead of products.
It lives in its own user feature package, exactly like product does. Package-by-feature keeps

paying off.

Two pieces make this honest rather than reckless:

Passwords are never stored as written. They're run through BCrypt, a deliberately slow hashing
function, and only the hash is saved. When someone logs in, you hash what they typed and
compare hashes — the real password is never written down anywhere. If your database leaks, the
attacker gets hashes, not passwords.

Spring Security does the plumbing through a UserDetailsService. This is the one interface

Spring Security uses to ask "fetch me the user with this username." You implement it to read from
your users table, hand Spring the stored hash, and let the framework do the comparison. You'll
meet it properly in the practical.

Each account also carries a single role — USER for customers, ADMIN for whoever runs the shop.
Registration is public and always creates a USER; you don't get to sign up as an admin, which

would rather defeat the point. The one admin account is seeded when the service starts, so there is
always someone who can manage the catalogue.

     You chose the harder, more honest path here

  A teaching shortcut exists — a single user hardcoded in memory — and it would have been less
  code. Building a real table means a User entity, a repository, password hashing and a seeded

  account. The payoff is that authentication stops being a special case and becomes the same
  persistence story you already know, applied to a new noun. The trade is more moving parts up front.

The login flow, end to end

Before you build it, hold the whole shape in your head. There's a one-time step, then a rhythm that
repeats.

Getting an account (once). A new customer POSTs a username and password to the public

register endpoint; the service BCrypt-hashes the password and saves a USER. The admin account
already exists — it was seeded at startup.

Logging in (each session).
```

## Page 9

```text
  1. A consumer sends username and password to the public login endpoint.
  2. The service looks the user up, hashes the supplied password, and compares it to the stored
   hash.

  3. On a match it mints a JWT — signed, carrying the username and their role, with an expiry —
   and returns it.

Using the token (every request after).

  1. The consumer stores the token and attaches it as an Authorization: Bearer <token>

   header.
  2. For an admin-only write (POST, PUT, DELETE on products), the service verifies the token and

   checks the role before the request reaches your controller. No token, or a broken one → 401. A
   valid token whose role is only USER → 403. An admin → through.
  3. For a public read (any GET), none of this applies — the request sails through as it always has.

The login endpoint hands out tokens; a security filter checks them on the way in. Everything else

you already built stays exactly where it is.

The whole thing in one picture — the two phases, and the public-read path that skips all of it:
```

## Page 10

```text
           JWT login flow — get a token, then use it on every write

             Consumer                       Service
            Bruno / browser               /api/v1 behind Traefik
    PHASE 1 — LOG IN (public endpoint)

                         POST /api/v1/auth/login
                         body: { username, password }
    1

                                  Look the user up in the users table,
    2                             BCrypt-hash the input and compare
                                  the real password is never stored — only its hash
                       200 OK — returns a signed JWT
    3

                      header . payload . signature
                     claims: sub · iat · exp · signed with the server's secret

    PHASE 2 — USE THE TOKEN
         Store the token, then attach it on
    4
         every later request: Authorization: Bearer …
                       Protected write + Bearer token
    5             e.g. DELETE /api/v1/products/42 — retiring the canned unicorn meat

                                  Verify the token before the controller:
                                  check the signature and the expiry — nothing else

                                     valid → reaches your controller, the write happens
                                  no / bad / expired token → 401 (before the controller)
                       Public read — no token needed
    6            e.g. GET /api/v1/products — browsing the dragon tears (vintage 2019)

                                     Sails straight through, exactly as before

           Verification checks signature + expiry only — no issuer/audience claims and no refresh tokens (out of scope).

Verification checks signature, expiry and role — no issuer/audience claims, no refresh tokens.

Where  this leaves you
```

![](lesson-06-assets/06.1-page-10-diagram.png)

## Page 11

```text
You should now be able to say, in your own words: the difference between authentication and
authorisation; why a customer and an admin holding equally valid tokens get different answers
from the same endpoint — a 403 versus a success — and how that differs from the 401 an
anonymous caller gets; what the three parts of a JWT are and why the payload is readable but not

forgeable; why a stateless token suits REST better than a server-side session; and why a leaked
database of BCrypt hashes is far less catastrophic than a leaked database of passwords. If any of
those is fuzzy, reread the relevant section before you start typing — the practical assumes them.

     One to sit with before the practical

  Your login endpoint has to be reachable by people who are not yet logged in — that's the whole point

  of it. The same is true of register: a brand-new customer has no token to send. So both of those
  paths must stay public, right alongside the product reads. What would go wrong if you forgot, and
  accidentally protected the very endpoints people use to get an account and a token in the first place?
  Hold that thought; it's a mistake worth making once, on purpose, in the practical.

Next file: standing up the User entity, BCrypt, the UserDetailsService and a login endpoint that
hands you a real token you can hold in your hand.
```

# 06.2 - OAuth 2.0 (Side Note) - Service Based Software Development

## Page 1

```text
06  - OAuth   2.0 (Side  Note)

     OAuth 2.0 in a Nutshell

  OAuth 2.0 is an authorization framework that allows an application to obtain access to resources on
  behalf of a user or itself without handling the user's password.

   In modern systems, OAuth 2.0 is often combined with OpenID Connect (OIDC) when the goal is

   user authentication and login.
```

## Page 2

![](lesson-06-assets/06.2-page-02-image-01.png)

## Page 3

```text
Authorization Code Flow with PKCE

Use case: User login for web, mobile, and single-page applications.

Why it exists

Instead of giving an application your username and password, you authenticate directly with a
trusted Identity Provider (IdP) such as Keycloak, Auth0, Azure AD, or Google.

The application receives tokens proving that authentication succeeded.

Flow Overview
```

## Page 4

```text
Step-by-Step

  1. The user requests a protected resource.
  2. The application redirects the user to the Identity Provider.

  3. The client generates:
      A code_verifier (random secret)

      A code_challenge (derived from the verifier)
```

![](lesson-06-assets/06.2-page-04-image-01.png)

## Page 5

```text
  4. The user authenticates and grants consent.
  5. The Identity Provider returns an authorization code.

  6. The application sends:
      The authorization code

      The original code_verifier

  7. The Identity Provider validates the verifier and issues tokens.
  8. The application validates the tokens and creates a user session.

What is PKCE?

PKCE (Proof Key for Code Exchange) protects against authorization code interception attacks.

Without PKCE:

  Attacker steals authorization code
          ↓
  Attacker exchanges code for tokens
          ↓
  Account compromised

With PKCE:

  Attacker steals authorization code
          ↓
```

![](lesson-06-assets/06.2-page-05-image-01.png)

## Page 6

```text
  No code_verifier available

          ↓
  Token exchange fails

     Modern Best Practice

  PKCE is now recommended for all OAuth clients, including traditional web applications, SPAs, and
  mobile apps.

Understanding  OAuth Tokens

After a successful OAuth 2.0 authentication and authorization process, the Identity Provider (IdP)

issues one or more tokens. These tokens allow applications to identify users, access protected
resources, and maintain authenticated sessions without repeatedly asking users to log in.

The type of token issued depends on the OAuth flow and the application's requirements. The
following table summarizes the most common token types you'll encounter:

  Token          Purpose                        Format

  Access Token   Used to call APIs              Often JWT

  ID Token       Contains user identity information JWT

  Refresh Token  Obtain new access tokens       Usually opaque
```

![](lesson-06-assets/06.2-page-06-image-01.png)

## Page 7

```text
Client Credentials Flow

Use case: Service-to-service communication.

Why it exists

Sometimes no user is involved.

A backend service may need to call another API directly using its own identity.

Examples:

   Payment service → Order API

   Reporting service → Data API

   Background job → Internal microservice

Flow Overview

Step-by-Step

  1. A service requests an access token.

  2. The Identity Provider authenticates the client.

  3. The Identity Provider issues an access token.
  4. The service calls protected APIs using the token.

Key Characteristics
```

![](lesson-06-assets/06.2-page-07-image-01.png)

## Page 8

```text
  Characteristic          Value

  User involved           ❌ No

  Login screen            ❌ No

  Consent screen          ❌ No

  Authentication          Client identity

  Common use case         Microservices and backend APIs

     Note

  The client is acting on its own behalf, not on behalf of a user.

Comparing  the Flows

  Feature             Authorization Code + PKCE Client Credentials

  User involved       ✅ Yes                   ❌ No

  Login process       ✅ Yes                   ❌ No

  Consent screen      ✅ Usually               ❌ No

  Returns user identity ✅ Often (OIDC)        ❌ No

  Used by             Web/Mobile Apps         Services/APIs

  Authentication target User                  Machine

  Typical outcome     User session            API access
```

## Page 9

```text
Key Takeaway

Authorization Code + PKCE is used when a human user logs into an application.

Client Credentials is used when one service needs to securely call another service without any
user involvement.

In short:

   User identity → Authorization Code Flow (+ PKCE)

   Machine identity → Client Credentials Flow
```

# 06.3 - Users, Registration and Login - Service Based Software Development

## Page 1

```text
06  - Users,  Registration   and  Login

     Before you start

  Your database should be running (docker compose up in the docker/ folder) and your product
  service from the earlier lessons should start cleanly — GET {{baseUrl}}/products returns your

  catalogue. Have both Bruno environments to hand, with the baseUrl variable your requests already
  use. The one bit of existing product code you'll touch is a single line, right below, that moves the
  endpoints under /api/v1; after that you're purely adding a new user/auth feature alongside the
  product code.

By the end of this file you'll be able to register a customer, log in, and get back a token you can

paste into a viewer and actually read. What you won't be able to do yet is stop anyone from writing
to your shop — every door stays wide open. That's on purpose. This file builds the machine that
cuts keys; the next one fits the locks.

First: move your product endpoints under /api/v1

Before you add anything, make the small namespacing change the theory flagged. Your product
API is moving under an /api/v1 prefix, and it has to happen now, because every auth endpoint
and security rule you build in this lesson assumes it.

It's a one-line change to your existing ProductController:

  // before
  @RestController
  @RequestMapping("/products")
  public class ProductController { ... }
  // after
  @RestController
  @RequestMapping("/api/v1/products")
  public class ProductController {
     // every endpoint inside is unchanged
  }

That single line moves all five product endpoints under /api/v1/products; the method-level

mappings (@GetMapping, @PostMapping, and so on) don't change. Then update each product
```

## Page 2

```text
request in your Bruno collection from {{baseUrl}}/products to {{baseUrl}}/api/v1/products
— the {{baseUrl}} part stays as it is — and re-run one to confirm the new path answers.

     Why /api/v1, and why now?

  Namespacing an API under a prefix like /api/v1 is a widespread convention — it keeps your
  resource endpoints cleanly separated from anything else the service exposes, and leaves room to
  evolve the API later without a scramble. You adopt it now, while the move costs one line and you

  have no external consumers to break. Every endpoint you add in this lesson — and in the lessons
  after it — lives under this prefix.

Step 1 — Add the dependencies

Open main-service/build.gradle.kts and add four lines to dependencies. This is the first time

 build.gradle.kts has grown since the error-handling lesson, so it's worth knowing what each
one is for.

  dependencies {
     // ... everything already there (web, JPA, validation, postgresql, springdoc)
  ...

     implementation("org.springframework.boot:spring-boot-starter-security")
     implementation("io.jsonwebtoken:jjwt-api:0.12.6")
     runtimeOnly("io.jsonwebtoken:jjwt-impl:0.12.6")
     runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.12.6")
  }

 spring-boot-starter-security is Spring Security itself — the framework that will intercept
requests and decide who gets through. The three jjwt lines are the JSON Web Token library:

 jjwt-api is what you write code against, and the other two are the implementation and the JSON
handling that only need to be on the classpath at runtime, which is why they're runtimeOnly rather
than implementation.

     Adding security locks everything — including your products

  The moment that security starter is on the classpath and you restart, Spring Security's default kicks
  in: every endpoint is protected, and your browser gets an ugly login form with a generated password

  printed in the console. Your product endpoints will start returning 401. Don't panic — that's the
  default, and in the next step you'll switch it off deliberately while you build the real rules. It's a useful
  thing to see once: security is on by default, and you opt out, not in.
```

## Page 3

```text
Step 2 — Add the settings

A token has to be signed with a secret, and tokens shouldn't live forever. Add these to main-
 service/src/main/resources/application.properties:

  # --- JWT (teaching settings) ---
  jwt.secret=please-change-this-to-a-long-random-value-of-at-least-32-bytes
  jwt.expiration-ms=3600000
  # --- Seeded admin, so there is always someone who can manage the catalogue ---
  seed.admin.username=admin
  seed.admin.password=admin-please-change

 jwt.expiration-ms is one hour in milliseconds. The secret must be at least 32 bytes long for the
signing algorithm you'll use — anything shorter and the library will refuse to start, which is the
library doing you a favour.

     These are learning settings, not production ones

  A signing secret sitting in a file in your repository, and an admin whose password is written down

  two lines below it, are both fine for learning and wrong for production. In the real world the secret
  comes from an environment variable or a secrets manager, and a seeded admin is forced to change
  its password on first login. Same honest shortcut as your database password — flagged so you don't
  carry the habit out the door.

Step 3 — Create the User entity and the Role

Make a new user feature package next to product, and put two files in it. First the role — there
are only two:

  package com.example.webshop.user;

  public enum Role {
     USER, // a customer: can register, log in, browse
     ADMIN // runs the shop: can manage the catalogue
  }

Then the entity. It's the same JPA you already know from Product — an @Entity, an id, some

columns — just pointed at people:

  package com.example.webshop.user;
```

## Page 4

```text
  import jakarta.persistence.*;

  @Entity
  @Table(name = "users")
  public class User {

     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long id;

     @Column(nullable = false, unique = true, length = 40)
     private String username;

     @Column(nullable = false)
     private String password; // a BCrypt hash, never the real password
     @Enumerated(EnumType.STRING)
     @Column(nullable = false, length = 10)
     private Role role;

     protected User() { } // JPA needs a no-args constructor

     public User(String username, String password, Role role) {
        this.username = username;
        this.password = password;
        this.role = role;
     }

     public Long getId() { return id; }
     public String getUsername() { return username; }
     public String getPassword() { return password; }
     public Role getRole() { return role; }
  }

Two things to notice. @Enumerated(EnumType.STRING) stores the role as the text "ADMIN" rather
than a number — so if you ever reorder the enum, your data doesn't silently mean something
different. And the password field holds a hash, not a password; the field name is a small lie you'll
see everywhere, so it's worth saying out loud.

     Why the table is users, not user

  user is a reserved word in PostgreSQL — name the table that and you'll get baffling syntax errors
  the first time Hibernate writes a query. @Table(name = "users") sidesteps it. This is exactly the
  kind of thing you only learn by being bitten, which is why it's worth a deliberate mention.

Step 4 — Create the repository
```

## Page 5

```text
Same pattern as ProductRepository. Spring writes the implementation from the method names:

  package com.example.webshop.user;

  import org.springframework.data.jpa.repository.JpaRepository;
  import java.util.Optional;

  public interface UserRepository extends JpaRepository<User, Long> {

     Optional<User> findByUsername(String username);
     boolean existsByUsername(String username);
  }

 findByUsername is the one login leans on — "fetch me the user with this name."
 existsByUsername is for registration, so you can refuse a name that's already taken.

Step 5 — Switch the default security off (for now)

Create a SecurityConfig next to your main application class and your GlobalExceptionHandler
— security configuration is cross-cutting, so it lives beside the entry point rather than inside a
feature package.

  package com.example.webshop;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.security.config.annotation.web.builders.HttpSecurity;
  import org.springframework.security.config.http.SessionCreationPolicy;
  import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
  import org.springframework.security.crypto.password.PasswordEncoder;
  import org.springframework.security.web.SecurityFilterChain;

  @Configuration
  public class SecurityConfig {

     @Bean
     public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
     }
     @Bean
     public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
          .csrf(csrf -> csrf.disable())
          .sessionManagement(s ->
  s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
          .authorizeHttpRequests(auth -> auth
```

## Page 6

```text
             .anyRequest().permitAll() // NOTHING is locked yet — the next
  file changes this line
          );
        return http.build();
     }
  }

Three deliberate choices here. The PasswordEncoder bean is BCrypt — every password you store

and check goes through it. csrf().disable() turns off cross-site-request-forgery protection,
which guards browser form sessions you don't have: your clients send a token on every request, so
there's no session cookie to forge. STATELESS tells Spring not to create server-side sessions at all,
which is the whole point of going with tokens. And anyRequest().permitAll() is the line that

undoes the lock-everything default from step 1 — for now. It's a placeholder you'll replace with the
real rules next.

Step 6 — Teach Spring how to find a user

Spring Security has one interface it uses to ask "fetch me the user with this username":
 UserDetailsService. Implement it in a new auth feature package, reading from your users
table:

  package com.example.webshop.auth;

  import com.example.webshop.user.User;
  import com.example.webshop.user.UserRepository;
  import org.springframework.security.core.authority.SimpleGrantedAuthority;
  import org.springframework.security.core.userdetails.UserDetails;
  import org.springframework.security.core.userdetails.UserDetailsService;
  import org.springframework.security.core.userdetails.UsernameNotFoundException;
  import org.springframework.stereotype.Service;
  @Service
  public class CustomUserDetailsService implements UserDetailsService {

     private final UserRepository users;

     public CustomUserDetailsService(UserRepository users) {
        this.users = users;
     }
     @Override
     public UserDetails loadUserByUsername(String username) {
        User user = users.findByUsername(username)
          .orElseThrow(() -> new UsernameNotFoundException("No user named " +
  username));

        return org.springframework.security.core.userdetails.User
```

## Page 7

```text
          .withUsername(user.getUsername())
          .password(user.getPassword())
          .authorities(new SimpleGrantedAuthority("ROLE_" +
  user.getRole().name()))
          .build();
     }
  }

This hands Spring a UserDetails — its own small view of a user: a name, the stored hash, and a

list of authorities. Notice the ROLE_ prefix.

     The ROLE_ prefix is a Spring convention worth knowing

  Spring Security splits "authorities" (any permission string) from "roles" (a special case). When you
  later write a rule like hasRole("ADMIN"), Spring actually looks for the authority ROLE_ADMIN — it
  adds the prefix for you on the checking side, so you must add it here on the granting side. Mismatch
  this and your admin will be mysteriously forbidden from everything. You'll see the prefix appear and

  disappear a couple of times; that's why.

Step 7 — Mint the tokens

Now the part the whole lesson is named after. A small service that, given a username and a role,
produces a signed JWT. Put it in the auth package:

  package com.example.webshop.auth;

  import io.jsonwebtoken.Jwts;
  import io.jsonwebtoken.security.Keys;
  import org.springframework.beans.factory.annotation.Value;
  import org.springframework.stereotype.Service;
  import javax.crypto.SecretKey;
  import java.nio.charset.StandardCharsets;
  import java.util.Date;

  @Service
  public class JwtService {

     private final SecretKey key;
     private final long expirationMs;

     public JwtService(@Value("${jwt.secret}") String secret,
                  @Value("${jwt.expiration-ms}") long expirationMs) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
     }
```

## Page 8

```text
     public String generateToken(String username, String role) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
          .subject(username) // the "sub" claim
          .claim("role", role) // your own claim — what they may do
          .issuedAt(now)     // "iat"
          .expiration(expiry) // "exp"
          .signWith(key)     // sign with the secret; this is the third
  part
          .compact();        // produce the header.payload.signature
  string
     }
  }

Read the builder top to bottom and you're looking at the payload from the theory file being
assembled claim by claim: subject is sub, your role claim rides alongside, issuedAt and
 expiration are iat and exp, and signWith produces the signature that makes the whole thing

tamper-evident. compact() joins it all into the one dotted string.

Step 8 — Seed the admin

Customers will register themselves in a moment, but nobody registers as an admin — so the one

admin account has to be planted. A CommandLineRunner runs once at startup; make it idempotent
so restarting doesn't try to create a second admin:

  package com.example.webshop.auth;

  import com.example.webshop.user.Role;
  import com.example.webshop.user.User;
  import com.example.webshop.user.UserRepository;
  import org.springframework.beans.factory.annotation.Value;
  import org.springframework.boot.CommandLineRunner;
  import org.springframework.security.crypto.password.PasswordEncoder;
  import org.springframework.stereotype.Component;

  @Component
  public class AdminSeeder implements CommandLineRunner {
     private final UserRepository users;
     private final PasswordEncoder encoder;
     private final String adminUsername;
     private final String adminPassword;

     public AdminSeeder(UserRepository users, PasswordEncoder encoder,
                  @Value("${seed.admin.username}") String adminUsername,
```

## Page 9

```text
                  @Value("${seed.admin.password}") String adminPassword) {
        this.users = users;
        this.encoder = encoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
     }

     @Override
     public void run(String... args) {
        if (!users.existsByUsername(adminUsername)) {
          users.save(new User(adminUsername, encoder.encode(adminPassword),
  Role.ADMIN));
        }
     }
  }

The existsByUsername guard is what makes this safe to run on every boot — the admin is created
the first time and left alone after that. Note the password goes through encoder.encode(...) on
the way in: even the seeded admin's password is stored only as a hash.

Step 9 — Build register and login

Now the two endpoints. First the small data carriers — two requests and two responses, with the
same Bean Validation you used on the product DTOs. Each is public, so each lives in its own file

named after it — RegisterRequest.java, LoginRequest.java, AuthResponse.java,
 UserResponse.java — all in the auth package:

  package com.example.webshop.auth;

  import jakarta.validation.constraints.NotBlank;
  import jakarta.validation.constraints.Size;

  public record RegisterRequest(
        @NotBlank @Size(min = 3, max = 40) String username,
        @NotBlank @Size(min = 8, max = 100) String password) { }

  public record LoginRequest(
        @NotBlank String username,
        @NotBlank String password) { }
  public record AuthResponse(String token, String tokenType, String username,
  String role) { }

  public record UserResponse(Long id, String username, String role) { }

(The two response records don't need the validation imports — those belong only in the two
request files.)
```

## Page 10

```text
     Four public records means four files

  Java allows only one public top-level type per file, named after it — so these four public records

  live in four files, the conventional one-type-per-file layout. If you'd rather keep them together, drop
  public from all four: they become package-private and can share a single AuthDtos.java, since
  the only code using them is the controller in this same package.

Then the controller:

  package com.example.webshop.auth;
  import com.example.webshop.user.Role;
  import com.example.webshop.user.User;
  import com.example.webshop.user.UserRepository;
  import jakarta.validation.Valid;
  import org.springframework.http.HttpStatus;
  import org.springframework.security.authentication.BadCredentialsException;
  import org.springframework.security.core.userdetails.UserDetails;
  import org.springframework.security.crypto.password.PasswordEncoder;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.server.ResponseStatusException;

  @RestController
  @RequestMapping("/api/v1/auth")
  public class AuthController {
     private final UserRepository users;
     private final PasswordEncoder encoder;
     private final CustomUserDetailsService userDetailsService;
     private final JwtService jwtService;

     public AuthController(UserRepository users, PasswordEncoder encoder,
                    CustomUserDetailsService userDetailsService, JwtService
  jwtService) {
        this.users = users;
        this.encoder = encoder;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
     }
     @PostMapping("/register")
     @ResponseStatus(HttpStatus.CREATED)
     public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        if (users.existsByUsername(request.username())) {
          throw new ResponseStatusException(HttpStatus.CONFLICT, "Username
  already taken");
        }
        User saved = users.save(
          new User(request.username(), encoder.encode(request.password()),
```

## Page 11

```text
  Role.USER));
        return new UserResponse(saved.getId(), saved.getUsername(),
  saved.getRole().name());
     }

     @PostMapping("/login")
     public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        UserDetails user;
        try {
          user = userDetailsService.loadUserByUsername(request.username());
        } catch (Exception notFound) {
          throw new BadCredentialsException("Invalid username or password");
        }
        if (!encoder.matches(request.password(), user.getPassword())) {
          throw new BadCredentialsException("Invalid username or password");
        }
        String role = user.getAuthorities().iterator().next()
                    .getAuthority().substring("ROLE_".length());
        String token = jwtService.generateToken(user.getUsername(), role);
        return new AuthResponse(token, "Bearer", user.getUsername(), role);
     }
  }
Walk through login, because it's the heart of it and it mirrors the theory exactly. You fetch the user

through the UserDetailsService — the "fetch me the user with this name" step. You compare
hashes with encoder.matches, which hashes what they typed and checks it against the stored
hash; the real password is never reconstructed. If either step fails you throw the same error both
times — never tell an attacker whether it was the username or the password that was wrong. Then

you pull the role back out of the authority (stripping that ROLE_ prefix) and mint the token.

 register is simpler: refuse a taken name with a 409, hash the password, save a USER — never an
 ADMIN — and hand back the created user. No token; registering and logging in are two separate
steps, exactly as the flow in the theory had it.

     The 409 here is the blunt version

  Throwing ResponseStatusException gives you a working 409 but not the tidy RFC 7807 body your

  GlobalExceptionHandler produces for products. If you want it consistent, route a "username taken"
  through your handler the same way you handled a duplicate SKU. Leaving that as optional polish so
  this file stays about auth.

Step 10 — Try it, and read your token
```

## Page 12

```text
Start the service locally (./gradlew bootRun). Because ddl-auto=update is still on, Hibernate
creates the users table for you, and the seeder plants the admin on startup — no down -v, no
manual SQL.

In Bruno, against your local environment, add two requests in a new auth folder:

   Register — POST {{baseUrl}}/api/v1/auth/register with a body like { "username":
   "wizard_fan", "password": "supersecret" }. You should get a 201 and a customer back.

   Login — POST {{baseUrl}}/api/v1/auth/login with the same credentials. You should get a
   200 and a token.

Copy the token from the login response and paste it into a JWT viewer (jwt.io, or any decoder).

You'll see exactly the three parts from the theory: a header, a payload reading sub, role, iat,
 exp, and a signature. Log in as the seeded admin and you'll see "role": "ADMIN" instead.

     Capture the token so you don't paste it by hand

  On the Login request, add a line to the post-response script using Bruno's bru.setEnvVar, which
  stashes a value from the response into an environment variable for later requests to use (you'll lean
  on the same trick again in the testing half):

   bru.setEnvVar("token", res.body.token);

  Now every login stashes the fresh token in a token environment variable. The next file's protected
  requests will send it as Authorization: Bearer {{token}} without you touching it. Add an empty
  token variable to both your local and server environments so it's there to fill.

     You'll know it worked when…

  Registering a new name returns 201, registering it a second time returns 409, a wrong password
  returns a generic failure, and a good login returns a token whose decoded payload shows the right

  role. If all four hold, your key-cutting machine works.

Step 11 — Commit  and deploy

The usual ritual, and the first time deployment carries a schema change with it.

  1. Commit and push from your machine.

  2. SSH into your VM and git pull.
```

## Page 13

```text
  3. Restart the service — nohup ./gradlew bootRun > app.log 2>&1 &. On startup it creates the
   users table and seeds the admin on the VM's database, just as it did locally.
  4. Switch Bruno to the server environment and run Register and Login. Confirm the token comes

   back and lands in your captured token variable.
  5. Debug anything that misbehaves while there's help in the room.

Where  this leaves you

You now have users in a table, a seeded admin, and a login endpoint that hands out signed, role-
bearing tokens — and you've watched one decode to reveal its sub, role, iat and exp. But look

closely at what you can still do: POST a product with no token at all, and it works. Every door is
wide open; all you've built so far is the machine that cuts keys.

The next file fits the locks. You'll write a filter that reads the token on the way in, and replace that
 permitAll line with the real rules — an anonymous write turned away with a 401, a customer's
write with a 403, and the admin let through to the stockroom.
```

# 06.4 - Securing the Endpoints - Service Based Software Development

## Page 1

```text
06  - Securing   the Endpoints

     Before you start

  The previous file should be done and working: you can register a customer, log in as that customer
  and as the seeded admin, and your Login request stashes the token in a {{token}} variable. Your

  service runs and your product endpoints still answer — wide open, for now. This file is where that
  stops.

Last file you built the machine that cuts keys. It hands out signed, role-bearing tokens, and you
watched one decode. But nothing is actually guarded yet — anyone can still POST a wizard hat into
your catalogue. This file fits the locks: a filter that reads the token on the way in, and rules that

decide who gets through.

Step 1 — Teach  JwtService  to read a token

So far your JwtService only writes tokens. To guard a request you have to read the one it carries —

verify the signature, check it hasn't expired, and pull out the claims. Add a parse method (and one
import) to the class:

  import io.jsonwebtoken.Claims;

     // ... existing key, constructor and generateToken(...) ...

     public Claims parse(String token) {
        return Jwts.parser()
          .verifyWith(key)      // recompute the signature with the
  same secret
          .build()
          .parseSignedClaims(token) // throws if the signature is wrong or
  the token is expired
          .getPayload();        // the claims: sub, role, iat, exp
     }

This is the verification from the theory, made concrete. verifyWith(key) recomputes the
signature using the same secret you signed with; if the token was tampered with, the signatures
won't match and parseSignedClaims throws. It also checks exp for you — an expired token
```

## Page 2

```text
throws too. No database, no lookup: the secret was already in memory, and everything else
travelled inside the token. Verification really is pure computation.

A bad or expired token makes this throw a JwtException. That's not an error to swallow loudly —
to the filter, it simply means "no valid identity here," which you'll treat the same as no token at all.

Step 2 — Write the filter

Now the piece that runs on every request: read the Authorization header, and if it carries a valid
token, tell Spring Security who this is. Put it in the auth package:

  package com.example.webshop.auth;
  import io.jsonwebtoken.Claims;
  import io.jsonwebtoken.JwtException;
  import jakarta.servlet.FilterChain;
  import jakarta.servlet.ServletException;
  import jakarta.servlet.http.HttpServletRequest;
  import jakarta.servlet.http.HttpServletResponse;
  import
  org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
  import org.springframework.security.core.authority.SimpleGrantedAuthority;
  import org.springframework.security.core.context.SecurityContextHolder;
  import org.springframework.web.filter.OncePerRequestFilter;

  import java.io.IOException;
  import java.util.List;
  public class JwtAuthFilter extends OncePerRequestFilter {

     private final JwtService jwtService;

     public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
     }

     @Override
     protected void doFilterInternal(HttpServletRequest request,
  HttpServletResponse response,
                            FilterChain filterChain) throws
  ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
          String token = header.substring(7);
          try {
             Claims claims = jwtService.parse(token);
             String username = claims.getSubject();
             String role = claims.get("role", String.class);
```

## Page 3

```text
             var authentication = new UsernamePasswordAuthenticationToken(
                   username,
                   null,
                   List.of(new SimpleGrantedAuthority("ROLE_" + role)));

  SecurityContextHolder.getContext().setAuthentication(authentication);
          } catch (JwtException ignored) {
             // bad or expired token → leave the context empty, treat as
  anonymous
          }
        }

        filterChain.doFilter(request, response);
     }
  }

Read what it does. It looks for a Bearer token; if there isn't one, it does nothing and the request
carries on as anonymous. If there is one, it parses it (which verifies signature and expiry), reads
the sub and role straight from the claims, and builds an Authentication whose authority is

 ROLE_ plus the role. No call to your UserDetailsService, no database — the role rode in on the
token, so the filter is pure computation, exactly as the theory promised. Notice the ROLE_ prefix is
back: you stripped it when minting the token at login, and you re-add it here so Spring's hasRole
checks line up. Same convention, both ends.

 OncePerRequestFilter guarantees this runs exactly once per request. And a malformed token

isn't an error you report — you swallow it and stay anonymous, which lets the rules below turn it
into an honest 401.

Step 3 — Replace the open door with real rules

Now rewrite SecurityConfig. Three things change: you plug the filter in, you swap that
 permitAll() for the actual rules, and you make sure "no valid token" comes back as a 401 rather
than Spring's default 403.

  package com.example.webshop;
  import com.example.webshop.auth.JwtAuthFilter;
  import com.example.webshop.auth.JwtService;
  import jakarta.servlet.http.HttpServletResponse;
  import org.springframework.context.annotation.Bean;
  import org.springframework.context.annotation.Configuration;
  import org.springframework.http.HttpMethod;
  import org.springframework.security.config.annotation.web.builders.HttpSecurity;
  import org.springframework.security.config.http.SessionCreationPolicy;
  import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
```

## Page 4

```text
  import org.springframework.security.crypto.password.PasswordEncoder;
  import org.springframework.security.web.SecurityFilterChain;
  import
  org.springframework.security.web.authentication.UsernamePasswordAuthenticationFil
  ter;

  @Configuration
  public class SecurityConfig {

     @Bean
     public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
     }

     @Bean
     public SecurityFilterChain filterChain(HttpSecurity http, JwtService
  jwtService) throws Exception {
        JwtAuthFilter jwtAuthFilter = new JwtAuthFilter(jwtService);
        http
          .csrf(csrf -> csrf.disable())
          .sessionManagement(s ->
  s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
          .authorizeHttpRequests(auth -> auth
             .requestMatchers("/api/v1/auth/**").permitAll()
             .requestMatchers(HttpMethod.GET,
  "/api/v1/products/**").permitAll()
             .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
             .requestMatchers("/api/v1/products/**").hasRole("ADMIN")
             .anyRequest().authenticated()
          )
          .exceptionHandling(e -> e.authenticationEntryPoint(
             (req, res, ex) ->
  res.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
          .addFilterBefore(jwtAuthFilter,
  UsernamePasswordAuthenticationFilter.class);
        return http.build();
     }
  }

The rules are read top to bottom, first match wins, so order matters:

   /api/v1/auth/** is public — register and login must be reachable by people who have no
   token yet. (This is the trap from the theory's closing question: protect this by accident and

   nobody can ever log in.)
   GET /api/v1/products/** is public — browsing stays open to everyone. Because this

   matches first, the admin-only rule below only ever applies to the writes.
   The Swagger and OpenAPI paths stay public so your documentation still opens.
```

## Page 5

```text
   Anything else under /api/v1/products/** — that's POST, PUT, DELETE — needs
   hasRole("ADMIN").

   anyRequest().authenticated() is the safety net: anything you didn't name still requires a
   valid token.

     Where 401 and 403 actually come from

  This is the line that makes the distinction real. When an anonymous request hits an admin-only
  endpoint, Spring routes it to the authenticationEntryPoint — which you set to return 401. When
  an authenticated request (a logged-in customer) hits the same endpoint, Spring routes it to its
  default access-denied handler instead — 403. Left to its defaults, Spring would have answered the

  anonymous caller with a 403 too; that one line is what makes "I don't know who you are" honestly a
  401, and "I know who you are, and no" a 403.

     Build the filter with new — don't make it a @Component

  It's tempting to annotate JwtAuthFilter with @Component and inject it. Don't. Spring Boot auto-
  registers any filter bean in the main servlet chain as well, where it can run before — and be silently
  overwritten by — Spring Security's own context handling, leaving you staring at valid admin tokens
  that somehow return 401. Constructing it here, inside the security chain, keeps it in exactly one place

  doing exactly one job.

Step 4 — Watch  the doors work in Bruno

Restart the service locally. First, add the token to your write requests: on Create product (POST),
Update product (PUT) and Delete product (DELETE), set a header Authorization: Bearer
 {{token}}. Reads need nothing.

Now walk the four cases against your local environment and watch each status code:

  1. Browse, no token. GET {{baseUrl}}/api/v1/products → 200. Window-shopping is still
   public.
  2. Write, no token. POST a product with the Authorization header turned off (or with

   {{token}} empty) → 401. The service doesn't know who you are.
  3. Write as a customer. Run Login as your registered customer (wizard_fan) so {{token}}

   holds a customer token, then POST a jar of bottled silence → 403. It knows exactly who you
   are, and the answer is still no.
```

## Page 6

```text
  4. Write as the admin. Run Login as the seeded admin, so {{token}} now holds an admin
   token, then POST again → 201. Through to the stockroom.

That sequence — 200, 401, 403, 201 — is the lesson. The same request, the same endpoint, three
different answers depending on who's asking.

     Two tokens, less re-logging-in

  Re-running Login every time you switch roles gets tedious. In each Login request's post-response

  script you can capture into a role-specific variable — bru.setEnvVar("adminToken",
  res.body.token) on an admin login, bru.setEnvVar("userToken", res.body.token) on a
  customer login — and then point a request at Bearer {{adminToken}} or Bearer {{userToken}}
  directly. Handy for showing the 403 and the 201 back to back.

     You'll know it worked when…

  Anonymous browsing returns 200; an anonymous write returns 401; a customer's write returns 403;
  an admin's write returns 201. Four requests, four outcomes. If all four line up, your service finally tells
  customers from admins from strangers.

Step 5 — Commit  and deploy

No schema change this time — the users table and the admin are already on the VM from last file.
This is purely new code and config.

  1. Commit and push from your machine.

  2. SSH into your VM and git pull.
  3. Restart the service — nohup ./gradlew bootRun > app.log 2>&1 &.

  4. Switch Bruno to the server environment and run the same four cases. Log in as the customer
   for the 403, as the admin for the 201, and confirm an anonymous write is turned away with a

   401.
  5. Sort out anything that misbehaves while there's help in the room.

Where  this leaves you

The shop has locks now. Browsing is open to anyone; registering and logging in get you a token;
and changing the catalogue is the admin's alone, with a 401 for strangers and a 403 for customers
```

## Page 7

```text
who reach for the stockroom. The token carries the role, the filter reads it without touching the
database, and the rules turn it into a decision — authentication and authorisation, working together
on every request.

That closes the security half of this lesson. But a shop with locks still has to prove those locks
work — that an anonymous write really is turned away, that a customer really does get a 403, that

the admin really gets through — and prove it automatically, not by clicking around once and hoping.
That is the testing half, next: you'll turn the Bruno collection you've been building into a suite that
checks the whole contract, the security rules you just wrote among them, and reports pass or fail in
a single run.
```

# 06.5 - API Testing - Service Based Software Development

## Page 1

```text
06  - API Testing

Up to now you have tested your service the way its author tests it. You know what each endpoint is

supposed to do because you wrote it. When you fire a request in Bruno and eyeball the response,
you are really just confirming what you already expected. That is fine for building — but it is not
testing.

Real testing means stepping outside your own head and treating the API the way a stranger would:
as a black box. A consumer does not know how your ProductService is wired or which exception

your advice catches. They know one thing — the contract. They send a request, they get a
response, and either the response is what the contract promised or it is not. Testing an API from
the outside is the discipline of checking that promise without ever looking inside the box.

     What this file covers

  The first half of this lesson locked the shop down. This half proves it behaves: what black-box API
  testing is and why it differs from reading your own code, the vocabulary every test is built from, why
  Bruno is the tool for it, and what kinds of checks a test can make — then the hands-on work of
  turning your collection into a suite that asserts the contract, the security rules you just wrote
  included. This document is about what you are testing and why.

Testing as a consumer

Imagine you did not build this service. Someone handed you its address and its documentation
and said "use it." You have no access to the source. You cannot put a breakpoint in the controller.
All you can do is what any external client can do: send HTTP requests and inspect what comes

back.

This is the black-box stance, and it is the right one for API testing for a simple reason: it is exactly
the position your real consumers are in. A frontend talking to your API, a mobile app, another
team's service — none of them can see inside. They depend entirely on the observable behaviour:

given this request, do I get the response the contract led me to expect?

When you test from the outside, you are checking the same thing your consumers depend on. You
are not verifying that your code is written a particular way — that is a different kind of testing, the
```

## Page 2

```text
inside-out kind, which you will meet later in the course. You are verifying that the contract holds.
Those are genuinely different questions, and a service can pass one while failing the other.

     Note

  There is a name for the inside-out counterpart: unit and integration tests, written in code, that verify
  your logic behaves correctly by calling it directly. Those come later in the course. The distinction
  worth holding now is this — code tests ask "is my logic correct?", API tests ask "does my service

  honour its contract to the outside world?" Both matter; neither replaces the other.

Key API testing concepts

Every API test, however simple or elaborate, is assembled from the same handful of parts. You

have met most of these already through building; here they are gathered as the vocabulary of
testing, defined from the consumer's side of the box.

Endpoint — a single addressable operation on the API, identified by its URL (and the method used
to call it). /api/v1/products is an endpoint; so is /api/v1/products/123. From the outside, the
endpoint is all you have — it is the door you knock on.

HTTP methods — the verb that says what you intend to do to the resource at an endpoint:

   GET — read. Fetch a resource or a list. Should change nothing on the server.

   POST — create. Send data to make a new resource.

   PUT — replace. Overwrite an existing resource entirely with the data you send.
   PATCH — partially update. Change only the fields you supply, leaving the rest alone.

   DELETE — remove. Delete the resource at the endpoint.

Headers — key-value metadata attached to a request or response, sitting alongside the body but
separate from it. Headers carry things like the content type (Content-Type: application/json),

authentication credentials, or signals like the Deprecation header from the theory. The consumer
both sends headers and reads them back.

Query parameters — values appended to the URL after a ? that refine a request without changing
which endpoint it hits: /api/v1/products?category=potions. Typically used for filtering, sorting,
and paging. They are part of the request the consumer composes.
```

## Page 3

```text
Request body — the data the consumer sends in the request, used by methods that carry a payload
(POST, PUT, PATCH). For your service this is JSON describing a product to create or update. GET
and DELETE typically have no body.

Response body — the data the service sends back. Usually JSON: a product, a list of products, or —
when something goes wrong — a structured error like the RFC 7807 problem details you built last

lesson. This is the main thing a consumer inspects.

Status code — the three-digit number on every response that summarises the outcome: 200 OK,
 201 Created, 204 No Content, 400 Bad Request, 404 Not Found, 409 Conflict, 500 Server Error.
From the outside, the status code is the first and fastest signal of what happened — often you
check it before you even look at the body.

Authentication — how the consumer proves who they are, so the service can decide whether to

allow the request. Often a token or key sent in a header. Endpoints may be public or protected; a
protected endpoint should refuse an unauthenticated caller. You will add authentication to your
own service later in the course — for now, know it as the thing a test must account for when an
endpoint is locked.

Assertions (tests) — the checks that turn "I looked at the response and it seemed fine" into "the

response provably met the contract." An assertion is a statement that must be true: the status code
is 200, the body has a name field, the price is a positive number. If the statement holds, the test
passes; if it does not, the test fails and tells you so. Assertions are what make testing repeatable

instead of a matter of squinting at output.

     Tip

  Notice that every one of these is observable from outside the box. URL, method, headers,
  parameters, request body, response body, status code, the token you send — a consumer composes
  some of these and inspects the rest. None of them require seeing your source. That is precisely why
  they are the right material for testing the contract: they are the contract.

Why  Bruno for API testing

You have been using Bruno since week one to send requests and read responses by eye. That is
the manual version of exactly what we have been describing — you, acting as the consumer,

knocking on each door and judging the answer yourself.
```

## Page 4

```text
Bruno's value as a testing tool is that it can make those judgements for you, automatically and
repeatably. Instead of sending a request and looking at the result, you attach assertions to the
request that state what a correct result must be. Bruno sends the request and checks the result
against your assertions, and tells you pass or fail. The squinting becomes a verdict.

Concretely, Bruno can check:

   Whether endpoints work at all — does /api/v1/products respond, or is it down or moved?

   (The moment an endpoint moves or a deploy misfires, a status check is the first thing to catch
   it.)

   Whether responses are correct — does the body contain the fields it should, with sensible
   values? Is the product list actually a list?
   Whether status codes are what you expect — does a successful create return 201 and not

   200? Does a missing product return 404 and not 500?
   Whether authentication works — does a protected endpoint accept a valid token and refuse a

   missing or bad one? (Relevant once you add auth later in the course.)
   Whether request bodies and parameters are valid — does sending a blank name or a negative
   price get rejected with a 400, the way your validation promised?

Because these checks live inside the Bruno collection, and the collection lives in your git repository,
they travel with the code. Anyone who clones the repo can run them. They become executable
documentation: not a description of how the API is supposed to behave, but a runnable proof that
it does.

     Info

  This is the same Bruno collection you have been growing all along — you are not starting a new
  artifact. The requests you already have become the skeleton; the assertions you add to them are the
  testing layer. A request that just fetched a product becomes a request that fetches a product and
  confirms the response is shaped correctly. The collection stops being a convenience and becomes a
  test suite.

What  an assertion looks like

You will write these properly in the hands-on document. The point here is just to see the shape of
the thing, so the concept is concrete.
```

## Page 5

```text
An assertion names something about the response and states what must be true of it. In Bruno, a
set of assertions on a request reads roughly like this:

  res.status      equals  200
  res.body.name   equals  "Canned Unicorn Meat"
  res.body.price  isNumber
  res.body.stock  gte     0

Read top to bottom, that is a contract written as checks: this request must come back 200; the

returned product must be named Canned Unicorn Meat; its price must be a number; its stock must be
zero or more. Send the request, and Bruno reports each line as pass or fail.

The same approach checks the unhappy paths, which are just as much a part of the contract:

  // requesting a product that does not exist
  res.status      equals  404
  res.body.title  equals  "Product not found"

  // creating a product with a blank name
  res.status      equals  400
  res.body.title  equals  "Validation failed"

That second pair is testing the error behaviour you built last lesson — the RFC 7807 problem
details. A consumer relies on those errors being predictable just as much as they rely on the happy

path working. An assertion that a bad request returns a 400 with the right title is checking a
real promise.

     Note

  These snippets are illustrative — the exact syntax Bruno uses, and where you write assertions versus
  a small test script, is the hands-on document's job. What matters now is the mental model: an

  assertion is a single true-or-false claim about an observable part of the response, and a test is a
  stack of them. If every claim holds, the contract held.

     Success

  You will know the idea has landed when you stop thinking of a Bruno request as "a thing that fetches
  data" and start thinking of it as "a thing that proves the endpoint behaves." Same request, one shift in
  purpose: from looking, to checking.
```

## Page 6

```text
Where  this leaves you

You now have the stance and the vocabulary of API testing. The stance is black-box: test the
service as a consumer would, from outside, against the contract, without reaching inside for the

source. The vocabulary — endpoint, method, headers, parameters, request and response bodies,
status codes, authentication, assertions — is the material every test is built from, and all of it is
observable from outside the box, which is exactly why it is the right material.

You know why Bruno suits this job: it turns the manual eyeballing you already do into automatic,
repeatable assertions that live in your repository and travel with the code. And you have seen the

shape of an assertion — a single true-or-false claim about a response — and how a stack of them
checks both the happy path and the error behaviour you already built.

What you have not done yet is write them. That is the next document: assertions on real requests,
Bruno variables so your collection survives a path change like the one you just made without a
dozen manual edits, and running the whole collection as a suite so a single command tells you

whether your API still honours its contract end to end.
```

# 06.6 - Bruno as a Testing Tool - Service Based Software Development

## Page 1

```text
06  - Bruno  as  a Testing  Tool

     Before you start

  Your service should be running with its endpoints under /api/v1/products — you moved them
  there in the security half of this lesson — and your Bruno collection should have a request for each

  product endpoint plus the register and login requests you just added, working against both your
  local and server environments. If your requests fire and return data, you're ready to make them
  test that data instead of just showing it.

The previous documents made the case: testing means checking the contract from the outside,
and Bruno can do that checking for you instead of you doing it by eye. Last lesson you wrote your

very first assertions — a couple of status-code checks on your error requests. This document takes
that seed and grows it into a real test suite: assertions on response bodies, variables so the
collection survives change, and a single command that runs the whole thing and tells you pass or
fail.

You are not starting a new collection. Every request you already have becomes a test by gaining

assertions. That is the shift — same requests, new purpose.

Step 1 — From  looking to asserting

Open your GET /api/v1/products/{id} request — the one that fetches a single product. Right
now you send it and read the response. You are going to add assertions so Bruno reads it for you.

Bruno gives you two ways to write tests, and you will use both. The first is the Assert tab: a
declarative table where each row is one check — an expression, an operator, and an expected
value. No code. Open the Assert tab on your request and add a row:

  Expr: res.status Operator: eq Value: 200

 res.status is the response's status code. eq means "equals". Save (Ctrl+S) and send. The result

shows in the Tests panel: one assertion, passed. Now break it on purpose — change the value to
 201 and send again. It fails, and Bruno tells you it expected 201 and got 200. That failure is the
whole point: the check is real, not decorative.
```

## Page 2

```text
     Tip

  res.status is the single most valuable assertion you can write, and the cheapest. It catches a

  startling number of problems — an endpoint that moved, a service that is down, a request that fell
  through to the wrong handler — before you even look at the body. Put a status assertion on every
  request in your collection. It is the floor.

Step 2 — Assert on the response body

A status code tells you the request succeeded; it does not tell you the body was right. That is the
next layer, and it is where assertions start earning their keep. Stay on the Assert tab and add rows
that reach into the response body with res.body:

  Expr: res.body.name Operator: eq Value: Canned Unicorn Meat
  Expr: res.body.price Operator: isNumber
  Expr: res.body.stock Operator: gte Value: 0

Read those as claims about the returned product: its name must equal the expected string, its
price must be a number, its stock must be zero or more. res.body.name digs into the JSON the
same way your code would — dot into the field you want. The operators do the rest: eq for exact

match, isNumber for a type check, gte for "greater than or equal".

     Note

  The operator vocabulary is small and readable. Comparison: eq, neq, gt, gte, lt, lte. Strings:
  contains, notContains, startsWith, endsWith, matches (a regex). Types: isNumber, isString,
  isBoolean, and so on. You rarely need more than a handful. Reach for the simplest operator that
  expresses the claim — isNumber says "this is a price-shaped thing" more honestly than asserting

  one exact value that will change the moment someone edits the product.

     Tip

  Assert on shape and constraints, not on brittle exact values, wherever you can. res.body.price
  isNumber keeps passing when the price changes; res.body.price eq 12.50 breaks the day
  someone edits it, even though nothing is actually wrong. Save exact-value assertions for things that
  genuinely must not change — an id you just created, an error title, a fixed enum.
```

## Page 3

```text
Step 3 — Test the unhappy paths

The contract is not just the happy path. Last lesson you built RFC 7807 error responses — a 404
with a "Product not found" title, a 400 with "Validation failed". Those promises deserve assertions

exactly as much as the successful reads do, because consumers depend on predictable errors.

On your "get a product that does not exist" request (an ID you know is absent), assert the error
contract:

  Expr: res.status  Operator: eq Value: 404
  Expr: res.body.title Operator: eq Value: Product not found

On your "create a product with a blank name" request, assert the validation contract:

  Expr: res.status  Operator: eq Value: 400
  Expr: res.body.title Operator: eq Value: Validation failed

These are the assertions you started last lesson, now deepened from status-only to status-plus-

body. A consumer who sees a 404 needs to know it arrives in the problem-details shape they can
parse — so you check the shape, not just the code.

     Success

  You now have a collection where the happy paths confirm correct data and the error paths confirm
  correct errors. That is a meaningful definition of done for "does my API honour its contract?" — both

  halves of the contract are checked, automatically, every time you send.
```

![](lesson-06-assets/06.6-page-03-image-01.png)

## Page 4

```text
Step 4 — Variables so the collection survives change

You felt this in the security half: moving everything to /api/v1 meant editing every request that
hardcoded /products. Variables are the fix. Instead of writing the base of the URL into every

request, you write it once and reference it everywhere.

You already have two environments, local and server. Each should define a base URL variable.
In your local environment:

  baseUrl: http://localhost:8080

And in server, the same name pointing at the VM:

  baseUrl: http://<your-vm-ip>:8080

Now rewrite each request's URL to use the variable with the {{...}} syntax:

  {{baseUrl}}/api/v1/products
  {{baseUrl}}/api/v1/products/{{productId}}

Switching between local and server is now just switching the environment — the baseUrl swaps
and every request follows. And the next time a path changes, you edit it in far fewer places.

     Info

  This is also why the Bruno collection is portable, which matters because it lives in your git repository.
  Someone who clones your repo gets the requests and the assertions, picks their environment, and
  runs your tests against their own service. No hardcoded machine-specific URLs to find and replace.
  The variable is what makes "executable documentation committed to git" actually executable on
  someone else's machine.

You can capture values into variables too, not just read them. In the Tests tab of your POST (create

product) request, save the new product's id so later requests can use it:

  test("Status is 201", function() {
     expect(res.status).to.equal(201);
  });
  test("Capture new product id", function() {
     expect(res.body.id).to.be.a('number');
     bru.setEnvVar("productId", res.body.id);
  });
```

## Page 5

```text
Now a GET {{baseUrl}}/api/v1/products/{{productId}} right after will fetch exactly the
product you just created. The collection starts to tell a story — create, then read back what you
created — instead of being a pile of independent requests.

Step 5 — The Tests tab and why it exists

You have met both tabs now, so it is worth being clear on the difference, because they are easy to
confuse.

The Assert tab is declarative — rows of expression/operator/value, no code, ideal for the
straightforward "this field equals that" checks that make up most of a suite. The Tests tab is
JavaScript, using the Chai assertion library, for anything the declarative form cannot express:

capturing a value into a variable (as you just did), checking something computed, or asserting
across multiple fields with logic between them.

  test("Response is a non-empty list", function() {
     expect(res.body).to.be.an('array');
     expect(res.body.length).to.be.above(0);
  });

That checks the product list endpoint returns an array with something in it — a claim the row-based

Assert tab cannot make as cleanly. Use the Assert tab by default; reach for the Tests tab when a
check needs real logic.
```

![](lesson-06-assets/06.6-page-05-image-01.png)

## Page 6

```text
     Warning

  A subtle gotcha worth knowing: historically, a failing assertion on the Assert tab did not always fail a

  collection run the way a failing Tests-tab test does, even though both show red in the request view.
  Behaviour has improved across Bruno versions, but if you are relying on a run's overall pass/fail
  verdict — which you are, in the next step — prefer the Tests tab for the checks that absolutely must
  gate the run, or verify your version fails the run on a broken assertion. When in doubt, a one-line
  test(...) wrapper around a critical check is the safe choice.

Step 6 — Run the whole collection as a suite

Individual requests passing is good. The real prize is running the entire collection in one go and
getting a single verdict: does my whole API still honour its contract? Bruno does this two ways.

In the app, use the collection runner — select the collection (or a folder), pick an environment, and

run. Every request fires in order, every assertion and test is checked, and you get a summary: how
many requests, how many assertions, how many passed.

From the command line, the Bruno CLI does the same and is scriptable. Install it and run against
an environment:

  npm install -g @usebruno/cli
```

![](lesson-06-assets/06.6-page-06-image-01.png)

## Page 7

```text
  # from inside the collection directory
  bru run --env local # run everything
  bru run Products --env local # run one folder

The output lists each request with its assertions ticked off, then totals:

  Requests: 6 passed, 6 total
  Assertions: 14 passed, 14 total
```

![](lesson-06-assets/06.6-page-07-image-01.png)

## Page 8

```text
     Tip

  The CLI's exit code reflects the result — 0 if everything passed, non-zero if anything failed. That is

  what makes this a real test suite rather than a demo: a single command that succeeds or fails as a
  whole. You will not wire it into anything automated in this course — that is the DevOps course's job,
  and you will be glad this is already here when you get there — but the capability is sitting in your
  repository, ready.

Run it against your server environment too, after deploying. A green run against the VM is the
strongest possible evidence that your deployed service behaves: not "it looked right when I clicked

around" but "every contract check passed against the running server".

Step 7 — Commit  and deploy

The assertions and the variables are part of the collection, and the collection is part of the
repository. Commit it alongside the code it tests.

  git add .
  git commit -m "Add Bruno assertions, variables and suite-runnable tests"
  git push

Then on the VM:

  ssh <your-vm>
  cd <your-repo>
  git pull
  # restart the service if needed

And the verification, which is now itself a test run:

   Switch Bruno to the server environment and run the whole collection

   Every request passes its status assertion; bodies and errors assert correctly

   Or, from the CLI: bru run --env server returns a clean, all-passed summary
```

## Page 9

```text
     Deployment happens in class

  Run the suite against the server in the deployment slot, with help on hand. A failing assertion against

  the VM that passes locally is one of the most useful things that can happen in class — it means local
  and deployed have drifted, and that is exactly the kind of bug you want to catch with a teacher in the
  room, not alone the night before submission.

Where  this leaves you

Your Bruno collection has crossed a line. It is no longer a convenient way to poke at your API by
hand — it is a test suite that checks the contract automatically. Every request asserts its status; the
important ones assert their body; the error paths assert that your RFC 7807 problems arrive in the
right shape. Variables hold the base URL and shared values, so switching environments is one click

and a path change is a handful of edits instead of dozens. And the whole thing runs as a suite, in
the app or from one CLI command that passes or fails as a unit.

That suite lives in git, travels with the code, and runs on anyone's machine against their own
environment. It is the "executable documentation" the course kept promising — not a description of
how the API should behave, but a runnable proof that it does.

You've now closed the loop on this lesson. In the first half you locked the shop down — only an
admin may change the catalogue, with a 401 for strangers and a 403 for customers. In this half
you made the service prove it: a suite that asserts the happy paths, the error paths, and the security
rules themselves, and passes or fails as a unit against a running server. A shop that is both

secured and demonstrably well-behaved is exactly what the submission asks you to hand in —
next.
```

# 06.7 - Submission - Service Based Software Development

## Page 1

```text
06  - Submission

This is where you hand in lesson 6. It has two halves, and the submission asks for both: a Bruno

collection that has grown from a request sender into a test suite that proves your contract holds,
and a service that now locks its doors — anyone may browse, customers may register and log in,
but only an admin may change the catalogue.

How  to submit

  1. Make sure your service runs cleanly — every product endpoint under /api/v1/products,
   register and login working, and the security rules enforced — both locally and on your VM.

  2. Confirm your Bruno collection points at the /api/v1 paths, has assertions on its requests,
   sends the token on writes, and runs green against your server environment.

  3. Commit everything — code and the Bruno collection together — and push to GitLab. The
   collection is part of the deliverable, not a side artifact.

  4. Pull on the VM, restart the service, and verify /api/v1/products answers there and the four
   security outcomes hold.

  5. Open the submission block below, copy it into your Moodle submission, and fill in the three top
   fields (self-evaluated grade, GitLab link, VM link).

  6. Work through the checklist honestly — tick only what is actually true of your repository and
   your running VM. Your self-evaluation is checked against your GitLab history at the end of the
   course.

  7. Write your grade justification (100 words or less, referencing the checklist) and complete the
   AI usage report.

     Submission deadlines

  Submit before the next class begins for full marks. Submitted after that but before the following

  class is one grade drop. More than a week late is not accepted outside a documented medical or
  personal crisis. This course builds week on week — staying current is not optional, it is how the
  course works. The gate closes when the next class starts.
```

## Page 2

```text
     Be prepared — you will demo your work

  You may be called at random to show your running system. For this lesson that means, against your

  VM: run your Bruno collection and show its assertions passing; decode one of your own tokens and
  point at sub, role, iat and exp; and — the heart of it — show the same product write returning
  200 to a browsing GET, 401 to a stranger, 403 to a logged-in customer, and 201 to the admin. Be
  ready to explain what an assertion is checking and why a 401 differs from a 403. "It works on my
  machine" is not a demo — the VM and the live run are.

     The database and backend must stay running

  Every check in this lesson talks to a live service backed by a live database, so both have to be up and
  stay up — for your own verification and for the demo. That means your PostgreSQL container

  (docker compose up in docker/) and your Spring Boot backend (./gradlew bootRun locally, or
  the nohup ./gradlew bootRun > app.log 2>&1 & run on the VM) running at the same time. The
  seeded admin, the users table and every product endpoint depend on both. A stopped database or
  a backend that quietly fell over is the most common reason a run that "worked earlier" suddenly
  returns errors — check they are both still alive before you submit or demo.

The submission  block

Copy everything inside the block below into Moodle, then fill it in.

  === SUBMISSION — Lesson 06: API Testing and Authentication ===
  Self-evaluated grade (1 / 2 / 3 / 4 / 5): ___
  GitLab repository link: ___
  VM running system link: ___

  --- CHECKLIST (mark [x] for done) ---

  Grade 1-2 (tested and locked — working locally and on the VM)
  [ ] All product endpoints moved under /api/v1/products, and every Bruno request
  updated to the new path
  [ ] At least one status-code assertion (res.status) on a request
  [ ] POST /api/v1/auth/register creates a customer and returns 201
  [ ] Registering a username that is already taken returns 409
  [ ] POST /api/v1/auth/login returns a token for valid credentials
  [ ] Wrong username and wrong password both return the same generic failure
  [ ] The seeded admin can log in
  [ ] You can decode one of your tokens and read sub, role, iat and exp
  [ ] Product reads (GET) still work with no token
```

## Page 3

```text
[ ] An anonymous product write (POST / PUT / DELETE) is refused with 401
[ ] A logged-in customer's product write is refused with 403
[ ] An admin's product write succeeds
[ ] Bruno sends the token as Authorization: Bearer {{token}} on writes
[ ] All of the above verified on the VM in the server environment

Grade 3-4 (the contract is checked, not just the happy path — and the rules
generalise)
[ ] Everything in 1-2
[ ] Status-code assertion on every request in the collection
[ ] Body assertions on the read endpoints (e.g. res.body.name, res.body.price
isNumber)
[ ] Error paths asserted — 404 returns the "Product not found" problem shape, 400
returns "Validation failed"
[ ] A baseUrl variable defined in both local and server environments, used by
every request
[ ] No credentials hardcoded in the Bruno collection — tokens come from variables
[ ] Bruno collection committed to GitLab alongside the code, and runs green
against the server
[ ] Screenshot of the GREEN Bruno collection test run result against the SERVER,
below this checklist
[ ] A standalone categories resource with a public GET list and GET by id
[ ] Category create / update / delete require an admin: anonymous -> 401,
customer -> 403, admin -> success
[ ] You wrote the security rules for the categories resource yourself — it is not
left open
Grade 5 (a runnable suite — and the customer's first real power)
[ ] Everything in 3-4
[ ] The whole collection runs as a suite (in-app runner or `bru run`) and passes
against the server, not just locally
[ ] At least one captured variable reused — e.g. a created product's id, or the
login token, saved with bru.setEnvVar and used by a later request
[ ] You have begun an orders resource: POST /api/v1/orders lets a logged-in
customer place an order
[ ] Placing an order requires authentication: anonymous -> 401, any logged-in
customer succeeds — not admin-only
[ ] The order records who placed it from the token, not from the request body
[ ] GET /api/v1/orders/{id} returns an order only to the customer who placed it
(someone else's -> 403 or 404)
[ ] Can explain the difference between the Assert tab and the Tests tab, and
between a 401 and a 403
--- GRADE JUSTIFICATION (100 words or less, reference the checklist) ---

--- AI USAGE REPORT ---
Did you use AI tools while doing this assignment?
Which AI tools?
Did it help, and how?
Did it get anything wrong, and what did you do about it?
What did you deliberately not use AI for?
```

## Page 4

```text
   Categories stand alone for now

Build the categories resource the same way you built products — its own entity, repository, DTOs and

controller — and secure it with the role rules you just learned. Don't try to link categories to products
yet; relationships between entities (foreign keys, @ManyToOne) are their own topic later in the course.
A standalone resource is exactly the right scope here. If you already added a categories resource
earlier in the course, this tier is mostly about securing it correctly.

   Grade 5 is a start, not the whole shop

An order is the natural next thing a webshop needs, and the point of this push is to feel where
authorisation goes next: placing an order belongs to a logged-in customer — not the admin, not the
public. That is a third shape of rule, beyond the admin-only and public ones you built. Reading an

order back adds a fourth: it must belong to the customer who placed it. Keep it small — placing one
order and reading it back is plenty. Keep the entity flat (an id, a username taken from the token,
never the body, a plain productId, a quantity); many-line orders need entity relationships, which
land later in the course. The owner comes straight from the token — authentication.getName() is
the very sub your filter put in the security context — which is exactly why a client can't place an

order as someone else. And you don't need a new security rule: your
anyRequest().authenticated() safety net already makes /api/v1/orders require a token.

   Tip

Your AI usage report is a learning journal, not a confession. The most useful answers are the specific
ones — a place AI gave you a Bruno assertion that did not match the actual syntax, or a Spring
Security rule that let a customer through when it should not have, and how you caught it. "What did
you deliberately not use AI for?" is worth a real answer: the parts you wanted to understand yourself
are usually the parts that show up in the exam.
```
