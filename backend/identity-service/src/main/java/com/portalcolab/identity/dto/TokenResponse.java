package com.portalcolab.identity.dto;

public record TokenResponse(String accessToken, String tokenType, boolean passwordChangeRequired) {}
