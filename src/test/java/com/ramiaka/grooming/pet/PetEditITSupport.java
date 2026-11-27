package com.ramiaka.grooming.pet;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ramiaka.grooming.shared.web.ApiPaths;
import com.ramiaka.grooming.support.DirectoryITSupport;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minidev.json.JSONValue;

/** Helpers shared by the pet edit / activation ITs. */
abstract class PetEditITSupport extends DirectoryITSupport {

    protected static final String PETS = ApiPaths.PETS;

    protected static String path(long id) {
        return PETS + "/" + id;
    }

    protected static String deactivatePath(long id) {
        return path(id) + "/deactivate";
    }

    protected static String reactivatePath(long id) {
        return path(id) + "/reactivate";
    }

    protected Map<String, Object> detail(long id) throws Exception {
        var body = getAuthorized(path(id))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$");
    }

    protected String versionOf(long id) throws Exception {
        return (String) detail(id).get("version");
    }

    /** Valid {@code PUT} body equal to the stored pet (a no-op update), carrying its current version. */
    protected Map<String, Object> editableCopy(long id) throws Exception {
        var current = detail(id);
        var body = new LinkedHashMap<String, Object>();
        for (var key : new String[] {
            "name",
            "specieId",
            "breedId",
            "sexId",
            "sizeId",
            "coatTypeId",
            "color",
            "notes",
            "vaccinationComplete",
            "dewormingComplete",
            "hasBittenBefore",
            "requiresMuzzle",
            "sterilized",
            "version"
        }) {
            body.put(key, current.get(key));
        }
        return body;
    }

    protected static String json(Map<String, Object> body) {
        return JSONValue.toJSONString(body);
    }

    protected static String versionBody(String version) {
        return "{\"version\":\"" + version + "\"}";
    }
}
