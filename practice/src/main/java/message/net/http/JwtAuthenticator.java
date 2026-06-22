package message.net.http;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.sun.net.httpserver.Authenticator;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpPrincipal;

public class JwtAuthenticator extends Authenticator {
    public static final String SECRET_KEY = "my-secret-key";

    @Override
    public Result authenticate(HttpExchange exch) {
        String authHeader = exch.getRequestHeaders().getFirst("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return new Failure(401);
        }

        String token = authHeader.replace("Bearer ", "");

        try {
            Algorithm algorithm = Algorithm.HMAC256(SECRET_KEY);
            JWT.require(algorithm)
                    .withIssuer("practice5-server")
                    .build()
                    .verify(token);

            return new Success(new HttpPrincipal("admin", "ROLE_USER"));
        } catch (JWTVerificationException exception) {
            return new Failure(401);
        }
    }
}