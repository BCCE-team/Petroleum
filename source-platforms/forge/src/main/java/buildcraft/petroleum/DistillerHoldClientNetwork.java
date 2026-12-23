package buildcraft.petroleum;

final class DistillerHoldClientNetwork {
    static void send(DistillerHoldRequest request) {
        DistillerHoldNetwork.send(request);
    }
}
