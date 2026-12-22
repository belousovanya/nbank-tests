package api.requests.skelethon.interfaces;

import api.models.BaseModel;

public interface CrudEndpointInterface {
    Object post();
    Object post(BaseModel model);
    Object get();
    Object get(long id);
    Object put(BaseModel model);
    Object delete(long id);
}
