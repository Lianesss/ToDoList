package server;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.time.Duration;

public class DurationAdapter extends TypeAdapter<Duration> {
    @Override
    public void write(JsonWriter out, Duration value) throws IOException {
        if (value == null) {
            out.nullValue();
        } else {
            out.value(value.toMinutes());
        }
    }

    @Override
    public Duration read(JsonReader in) throws IOException {
        // peek() - не двигая курсор смотрит что за ответ дает в данном месте
        if (in.peek() == com.google.gson.stream.JsonToken.NULL) {
            in.nextNull(); // поглощает и сдвигает курсор мимо null
            return null;
        }
        return Duration.ofMinutes(in.nextLong());
    }
}
