package com.ramiaka.grooming.pet;

import java.util.List;

public interface PetApi {

    List<PetSnapshot> createForClient(long clientId, List<NewPetCommand> pets);
}
