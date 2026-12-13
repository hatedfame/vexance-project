package wtf.vexance.combat.neuro;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class NeuroModel {
    public static final int formatVersion = 2;
    public static final int minHidden = 4;
    public static final int maxHidden = 256;
    public static final int minMixture = 1;
    public static final int maxMixture = 16;
    public static final float minTemperature = 0.35F;
    public static final float maxTemperature = 2.0F;

    private static final float minLogSigma = -4.0F;
    private static final float maxLogSigma = 1.5F;
    private static final float maxNormalizedFeature = 6.0F;

    private final int featureCount;
    private final int hiddenSize;
    private final int mixtureSize;
    private final float[] featureMean;
    private final float[] featureStd;
    private final float[][] inputWeights;
    private final float[][] hiddenWeights;
    private final float[] inputBias;
    private final float[] hiddenBias;
    private final float[][] outputWeights;
    private final float[] outputBias;
    private final float yawLimit;
    private final float pitchLimit;
    private final float validationLoss;
    private final int trainingSamples;
    private final float trainingMinutes;

    private NeuroModel(JsonObject json) {
        this.featureCount = json.get("features").getAsInt();
        this.hiddenSize = json.get("hidden").getAsInt();
        this.mixtureSize = json.get("mix").getAsInt();
        this.featureMean = parseVector(json.getAsJsonArray("featureMean"));
        this.featureStd = parseVector(json.getAsJsonArray("featureStd"));
        JsonArray limits = json.getAsJsonArray("limits");
        this.yawLimit = limits.get(0).getAsFloat();
        this.pitchLimit = limits.get(1).getAsFloat();
        JsonObject gru = json.getAsJsonObject("gru");
        this.inputWeights = parseMatrix(gru.getAsJsonArray("wi"));
        this.hiddenWeights = parseMatrix(gru.getAsJsonArray("wh"));
        this.inputBias = parseVector(gru.getAsJsonArray("bi"));
        this.hiddenBias = parseVector(gru.getAsJsonArray("bh"));
        JsonObject out = json.getAsJsonObject("out");
        this.outputWeights = parseMatrix(out.getAsJsonArray("w"));
        this.outputBias = parseVector(out.getAsJsonArray("b"));
        JsonObject training = json.has("training") ? json.getAsJsonObject("training") : new JsonObject();
        this.validationLoss = training.has("validationLoss")
            ? training.get("validationLoss").getAsFloat() : 0.0F;
        this.trainingSamples = training.has("samples") ? training.get("samples").getAsInt() : 0;
        this.trainingMinutes = training.has("minutes") ? training.get("minutes").getAsFloat() : 0.0F;
    }

    public static NeuroModel parse(String json) {
        try {
            return validate(JsonParser.parseString(json).getAsJsonObject());
        } catch (Exception exception) {
            return null;
        }
    }

    private static NeuroModel validate(JsonObject json) {
        if (!json.has("format") || json.get("format").getAsInt() != formatVersion) {
            return null;
        }

        if (!json.has("kind") || !"gru".equals(json.get("kind").getAsString())) {
            return null;
        }

        if (!json.has("units") || !"deg".equals(json.get("units").getAsString())) {
            return null;
        }

        if (!json.has("features") || json.get("features").getAsInt() != NeuroFeatures.count) {
            return null;
        }

        int hidden = json.get("hidden").getAsInt();
        int mixture = json.get("mix").getAsInt();
        if (hidden < minHidden || hidden > maxHidden || mixture < minMixture || mixture > maxMixture) {
            return null;
        }

        NeuroModel model = new NeuroModel(json);
        model.checkShapes();
        float[] state = model.newHiddenState();
        float[] features = new float[NeuroFeatures.count];

        for (int round = 0; round < 3; round++) {
            float[] output = model.forward(features, state);
            for (float value : output) {
                if (!Float.isFinite(value)) {
                    return null;
                }
            }

            for (float value : state) {
                if (!Float.isFinite(value)) {
                    return null;
                }
            }
        }

        return model;
    }

    private void checkShapes() {
        if (this.featureMean.length != this.featureCount || this.featureStd.length != this.featureCount) {
            throw new IllegalArgumentException("invalid feature normalization");
        }

        for (float value : this.featureStd) {
            if (!Float.isFinite(value) || value <= 1.0E-4F) {
                throw new IllegalArgumentException("invalid feature deviation");
            }
        }

        if (!Float.isFinite(this.yawLimit) || !Float.isFinite(this.pitchLimit)
            || this.yawLimit <= 0.0F || this.yawLimit > 180.0F
            || this.pitchLimit <= 0.0F || this.pitchLimit > 180.0F) {
            throw new IllegalArgumentException("invalid rotation limits");
        }

        checkMatrixShape(this.inputWeights, 3 * this.hiddenSize, this.featureCount);
        checkMatrixShape(this.hiddenWeights, 3 * this.hiddenSize, this.hiddenSize);
        checkMatrixShape(this.outputWeights, outputSize(this.mixtureSize), this.hiddenSize);
        if (this.inputBias.length != 3 * this.hiddenSize
            || this.hiddenBias.length != 3 * this.hiddenSize
            || this.outputBias.length != outputSize(this.mixtureSize)) {
            throw new IllegalArgumentException("invalid bias shape");
        }
    }

    private static int outputSize(int mixture) {
        return 1 + 5 * mixture;
    }

    private static void checkMatrixShape(float[][] matrix, int rows, int columns) {
        if (matrix.length != rows) {
            throw new IllegalArgumentException("invalid matrix rows");
        }

        for (float[] row : matrix) {
            if (row.length != columns) {
                throw new IllegalArgumentException("invalid matrix columns");
            }
        }
    }

    private static float[][] parseMatrix(JsonArray array) {
        float[][] matrix = new float[array.size()][];

        for (int row = 0; row < array.size(); row++) {
            matrix[row] = parseVector(array.get(row).getAsJsonArray());
        }

        return matrix;
    }

    private static float[] parseVector(JsonArray array) {
        float[] vector = new float[array.size()];

        for (int index = 0; index < array.size(); index++) {
            vector[index] = array.get(index).getAsFloat();
            if (!Float.isFinite(vector[index])) {
                throw new IllegalArgumentException("non-finite weight");
            }
        }

        return vector;
    }

    public int featureCount() {
        return this.featureCount;
    }

    public int hiddenSize() {
        return this.hiddenSize;
    }

    public int mixtureSize() {
        return this.mixtureSize;
    }

    public float yawLimit() {
        return this.yawLimit;
    }

    public float pitchLimit() {
        return this.pitchLimit;
    }

    public float validationLoss() {
        return this.validationLoss;
    }

    public int trainingSamples() {
        return this.trainingSamples;
    }

    public float trainingMinutes() {
        return this.trainingMinutes;
    }

    public float[] newHiddenState() {
        return new float[this.hiddenSize];
    }

    public float[] forward(float[] features, float[] hiddenState) {
        float[] normalized = new float[this.featureCount];
        for (int index = 0; index < this.featureCount; index++) {
            float value = (features[index] - this.featureMean[index]) / this.featureStd[index];
            normalized[index] = Math.max(-maxNormalizedFeature, Math.min(maxNormalizedFeature, value));
        }

        float[] inputGate = new float[3 * this.hiddenSize];
        float[] hiddenGate = new float[3 * this.hiddenSize];

        for (int gate = 0; gate < 3 * this.hiddenSize; gate++) {
            float sum = this.inputBias[gate];
            float[] inputRow = this.inputWeights[gate];
            for (int index = 0; index < inputRow.length; index++) {
                sum += inputRow[index] * normalized[index];
            }
            inputGate[gate] = sum;

            sum = this.hiddenBias[gate];
            float[] hiddenRow = this.hiddenWeights[gate];
            for (int index = 0; index < hiddenRow.length; index++) {
                sum += hiddenRow[index] * hiddenState[index];
            }
            hiddenGate[gate] = sum;
        }

        for (int unit = 0; unit < this.hiddenSize; unit++) {
            float reset = logistic(inputGate[unit] + hiddenGate[unit]);
            float update = logistic(inputGate[this.hiddenSize + unit] + hiddenGate[this.hiddenSize + unit]);
            float candidate = (float) Math.tanh(inputGate[2 * this.hiddenSize + unit]
                + reset * hiddenGate[2 * this.hiddenSize + unit]);
            hiddenState[unit] = (1.0F - update) * candidate + update * hiddenState[unit];
        }

        float[] output = new float[outputSize(this.mixtureSize)];
        for (int unit = 0; unit < output.length; unit++) {
            float sum = this.outputBias[unit];
            float[] row = this.outputWeights[unit];
            for (int index = 0; index < row.length; index++) {
                sum += row[index] * hiddenState[index];
            }
            output[unit] = sum;
        }

        return output;
    }

    public float movementProbability(float[] output) {
        return logistic(output[0]);
    }

    public int sampleComponent(float[] output, float temperature, float random) {
        float inverseTemperature = 1.0F / Math.max(minTemperature, Math.min(maxTemperature, temperature));
        float max = -Float.MAX_VALUE;
        for (int component = 0; component < this.mixtureSize; component++) {
            max = Math.max(max, output[1 + component] * inverseTemperature);
        }

        float sum = 0.0F;
        for (int component = 0; component < this.mixtureSize; component++) {
            sum += (float) Math.exp(output[1 + component] * inverseTemperature - max);
        }

        float cursor = Math.max(0.0F, Math.min(0.999999F, random)) * sum;
        for (int component = 0; component < this.mixtureSize; component++) {
            cursor -= (float) Math.exp(output[1 + component] * inverseTemperature - max);
            if (cursor <= 0.0F) {
                return component;
            }
        }

        return this.mixtureSize - 1;
    }

    public float componentYawMean(float[] output, int component) {
        return output[1 + this.mixtureSize + 2 * component];
    }

    public float componentPitchMean(float[] output, int component) {
        return output[1 + this.mixtureSize + 2 * component + 1];
    }

    public float componentYawSigma(float[] output, int component, float temperature) {
        return componentSigma(output, 1 + 3 * this.mixtureSize + 2 * component, temperature);
    }

    public float componentPitchSigma(float[] output, int component, float temperature) {
        return componentSigma(output, 1 + 3 * this.mixtureSize + 2 * component + 1, temperature);
    }

    private static float componentSigma(float[] output, int index, float temperature) {
        float logSigma = Math.max(minLogSigma, Math.min(maxLogSigma, output[index]));
        float scaledTemperature = Math.max(minTemperature, Math.min(maxTemperature, temperature));
        return (float) Math.exp(logSigma) * scaledTemperature;
    }

    private static float logistic(float value) {
        return 1.0F / (1.0F + (float) Math.exp(-value));
    }
}
