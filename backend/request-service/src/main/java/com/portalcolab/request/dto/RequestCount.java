package com.portalcolab.request.dto;

import com.portalcolab.request.domain.RequestStatus;
import com.portalcolab.request.domain.RequestType;

public record RequestCount(RequestType type, RequestStatus status, long total) {}
