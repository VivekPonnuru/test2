package com.progressrail.lts.events.ms.support;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.RSAKeyProvider;
import com.progressrail.lts.events.ms.config.AwsCognitoRSAKeyProvider;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;


public class TokenValidationSupport {


    public static void verifyToken(String token, String awsRegion, String userPoolId) {


        RSAKeyProvider keyProvider = new AwsCognitoRSAKeyProvider(awsRegion, userPoolId);
        Algorithm algorithm = Algorithm.RSA256(keyProvider);
        JWTVerifier jwtVerifier = JWT.require(algorithm).build();

        jwtVerifier.verify(token);
    }
}
