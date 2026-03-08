package ca.carleton.cmail.samhaskins.early_t3;

import lombok.val;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * A record that {@link #ownedShares()} of {@link #asset()} were owned
 * on {@link #date()} in {@link #account()}.
 */
public record OwnedAssetRecord(
        String account,
        String asset,
        LocalDate date,
        double ownedShares
) {
    static private final String JSON_KEY_ACCOUNT = "account";
    static private final String JSON_KEY_DATE = "date";
    static private final String JSON_KEY_OWNED_SHARES = "ownedShares";

    static public Stream<OwnedAssetRecord> ownedAssetRecordsFromJson(JSONObject json) {
        String account = json.getString(JSON_KEY_ACCOUNT);
        return json.keySet()
                .stream()
                .filter(x -> !JSON_KEY_ACCOUNT.equals(x))
                .flatMap(asset -> {
                    JSONArray records = json.getJSONArray(asset);
                    return IntStream.range(0, records.length())
                            .mapToObj(i -> {
                                try {
                                    val record = records.getJSONObject(i);
                                    return new OwnedAssetRecord(
                                            account,
                                            asset,
                                            JsonSupport.getDate(record, JSON_KEY_DATE),
                                            record.getDouble(JSON_KEY_OWNED_SHARES)
                                    );
                                } catch (DateTimeParseException | IllegalArgumentException | JSONException e) {
                                    throw new IllegalArgumentException(
                                            String.format("error parsing '%s' record %s", asset, i), e);
                                }
                            });
                });
    }

    public OwnedAssetRecord {
        if (0 > ownedShares) {
            throw new IllegalArgumentException("# of owned shares may not be negative");
        }
    }
}
