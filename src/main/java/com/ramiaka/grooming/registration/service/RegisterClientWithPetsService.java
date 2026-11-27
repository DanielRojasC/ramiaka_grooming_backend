package com.ramiaka.grooming.registration.service;

import com.ramiaka.grooming.registration.controller.dto.ClientWithPetsResponse;
import com.ramiaka.grooming.registration.controller.dto.RegisterClientWithPetsRequest;
import java.util.UUID;

public interface RegisterClientWithPetsService {

    ClientWithPetsResponse register(RegisterClientWithPetsRequest request, UUID idempotencyKey);
}
